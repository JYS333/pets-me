#!/usr/bin/env python3
"""生成 sql/pets-me-region.sql（pm_region 省市区县建表 + 种子数据）。

数据来源（随仓库快照保存在本目录，保证离线可重放）：
  * pca-code.json   china-division@2.7.0/dist/pca-code.json
                    https://www.npmjs.com/package/china-division
                    上游：https://github.com/modood/Administrative-divisions-of-China
                    内容：31 个省级 + 地级 + 县级，编码取自 GB/T 2260。
  * HK-MO-TW.json   china-division@2.7.0/dist/HK-MO-TW.json
                    港澳台三级结构（上游未给编码，本脚本按国标前缀补扩展码）。

用法：
    python3 build_region_sql.py            # 覆盖写 ../sql/pets-me-region.sql
    python3 build_region_sql.py --check    # 只校验不写盘

id 规则（稳定、可读、不随数据顺序漂移）：
    省级 1..N 按国标顺序；市级 1001..；区县级 10001..
    code 为 GB/T 2260 六位行政区划代码（港澳台为扩展码，见文件头说明）。
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

BASE = Path(__file__).resolve().parent
OUT = BASE.parent.parent / "sql" / "pets-me-region.sql"

PROVINCE_BASE = 1
CITY_BASE = 1001
COUNTY_BASE = 10001

# 直辖市：city 级显示名改为省级名；重庆的「市辖区」「县」合并为一个城市节点。
MUNICIPALITIES = {"11": "北京市", "12": "天津市", "31": "上海市", "50": "重庆市"}

# 港澳台：上游只给名称，编码按国标前缀补扩展码（省 71/81/82）。
HK_MO_TW_CODES = {"香港特别行政区": "81", "澳门特别行政区": "82", "台湾省": "71"}


def load(name: str):
    with open(BASE / name, encoding="utf-8") as fh:
        return json.load(fh)


def sql_str(value: str) -> str:
    return "'" + value.replace("\\", "\\\\").replace("'", "''") + "'"


def build_rows():
    """返回 (province, city, county) 三段行：[id, parent_id, level, code, name, sort_order]"""
    pca = load("pca-code.json")
    special = load("HK-MO-TW.json")

    provinces = []
    cities = []
    counties = []

    next_province = PROVINCE_BASE
    next_city = CITY_BASE
    next_county = COUNTY_BASE

    def add_province(code2: str, name: str, sort_order: int) -> int:
        nonlocal next_province
        pid = next_province
        next_province += 1
        provinces.append([pid, 0, 1, code2 + "0000", name, sort_order])
        return pid

    def add_city(pid: int, code6: str, name: str, sort_order: int) -> int:
        nonlocal next_city
        cid = next_city
        next_city += 1
        cities.append([cid, pid, 2, code6, name, sort_order])
        return cid

    def add_county(cid: int, code6: str, name: str, sort_order: int) -> None:
        nonlocal next_county
        counties.append([next_county, cid, 3, code6, name, sort_order])
        next_county += 1

    for province_sort, province in enumerate(pca):
        pcode = province["code"]
        pid = add_province(pcode, province["name"], province_sort + 1)
        municipality = MUNICIPALITIES.get(pcode)

        city_sort = 0
        merged_municipality_city = None
        for city in province.get("children") or []:
            city_sort += 1
            child_rows = city.get("children") or []
            if municipality:
                # 直辖市的「市辖区」「县」都归并到同一个城市节点，避免出现
                # 「北京市 / 市辖区」「重庆市 / 县」这类不适合直接展示的层级。
                if merged_municipality_city is None:
                    merged_municipality_city = add_city(
                        pid, pcode + "0100", municipality, 1
                    )
                for seq, county in enumerate(child_rows):
                    add_county(merged_municipality_city, county["code"], county["name"], seq + 1)
                continue
            cid = add_city(pid, city["code"] + "00", city["name"], city_sort)
            for seq, county in enumerate(child_rows):
                add_county(cid, county["code"], county["name"], seq + 1)

    # 港澳台：结构为 省级 → 片区/地市 → 区县，编码按国标前两位补位。
    for province_sort, (province_name, groups) in enumerate(special.items()):
        prefix = HK_MO_TW_CODES[province_name]
        pid = add_province(prefix, province_name, len(provinces) + 1)
        for city_sort, (city_name, districts) in enumerate(groups.items(), start=1):
            city_code = f"{prefix}{city_sort:02d}00"
            cid = add_city(pid, city_code, city_name, city_sort)
            for county_sort, county_name in enumerate(districts, start=1):
                county_code = f"{prefix}{city_sort:02d}{county_sort:02d}"
                add_county(cid, county_code, county_name, county_sort)

    return provinces, cities, counties


def check_unique(provinces, cities, counties):
    ids = [row[0] for row in provinces + cities + counties]
    codes = [(row[2], row[3]) for row in provinces + cities + counties]
    duplicates = {value for value in ids if ids.count(value) > 1}
    if duplicates:
        raise SystemExit(f"id 冲突：{sorted(duplicates)[:10]}")
    dup_codes = {value for value in codes if codes.count(value) > 1}
    if dup_codes:
        raise SystemExit(f"code 冲突：{sorted(dup_codes)[:10]}")
    for row in provinces + cities + counties:
        if len(row[3]) > 12:
            raise SystemExit(f"code 过长：{row}")


def render(provinces, cities, counties) -> str:
    def emit(title: str, rows) -> str:
        lines = [f"-- {title}：{len(rows)} 行"]
        chunk = []
        for row in rows:
            rid, parent, level, code, name, sort_order = row
            chunk.append(
                f"  ({rid}, {parent}, {level}, {sql_str(code)}, {sql_str(name)}, {sort_order})"
            )
        lines.append(
            "INSERT INTO `pm_region` (id, parent_id, level, code, name, sort_order) VALUES"
        )
        lines.append(",\n".join(chunk))
        lines.append(
            "ON DUPLICATE KEY UPDATE\n"
            "  parent_id = VALUES(parent_id),\n"
            "  level = VALUES(level),\n"
            "  code = VALUES(code),\n"
            "  name = VALUES(name),\n"
            "  sort_order = VALUES(sort_order);\n"
        )
        return "\n".join(lines)

    header = (BASE / "region_sql_header.sql").read_text(encoding="utf-8")
    body = "\n".join(
        [
            emit("1 省级行政区", provinces),
            emit("2 地级行政区", cities),
            emit("3 县级行政区", counties),
        ]
    )
    return header + "\n" + body + "\nSELECT COUNT(*) AS pm_region_total FROM `pm_region`;\n"


def main() -> int:
    provinces, cities, counties = build_rows()
    check_unique(provinces, cities, counties)
    if "--check" in sys.argv:
        print(
            f"OK 省级 {len(provinces)} / 市级 {len(cities)} / 县级 {len(counties)}，"
            f"id 与 code 均唯一"
        )
        return 0
    OUT.write_text(render(provinces, cities, counties), encoding="utf-8")
    print(
        f"写入 {OUT}：省级 {len(provinces)} / 市级 {len(cities)} / 县级 {len(counties)}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
