param(
    [Parameter(Mandatory = $true)]
    [string]$Token,
    [string]$BaseUrl = "http://127.0.0.1:8080"
)

$ErrorActionPreference = "Stop"
$headers = @{ Authorization = "Bearer $Token" }
$tableConfig = @{
    audit_tasks = @("AuditTask", "Audit Task", "audit")
    feed_dismissals = @("FeedDismissal", "Feed Dismissal", "dismissal")
    media_cleanup_tasks = @("MediaCleanupTask", "Media Cleanup", "mediaCleanup")
    media_files = @("MediaFile", "Media File", "media")
    messages = @("Message", "Message", "message")
    pet_avatar_configs = @("PetAvatarConfig", "Avatar Config", "avatar")
    pet_care_records = @("PetCareRecord", "Care Record", "care")
    pet_milestones = @("PetMilestone", "Milestone", "milestone")
    pet_timeline_items = @("PetTimelineItem", "Timeline", "timeline")
    pets = @("Pet", "Pet", "pet")
    pm_user_profile = @("PmUserProfile", "User Profile", "profile")
    post_images = @("PostImage", "Post Image", "postImage")
    post_likes = @("PostLike", "Post Like", "postLike")
    posts = @("Post", "Post", "post")
    reports = @("Report", "Report", "report")
    vote_ballots = @("VoteBallot", "Vote Ballot", "ballot")
    vote_options = @("VoteOption", "Vote Option", "voteOption")
    votes = @("Vote", "Vote", "vote")
}

$list = Invoke-RestMethod -Uri "$BaseUrl/tool/gen/list?pageNum=1&pageSize=200" -Headers $headers
$queryFields = @(
    "id", "user_id", "pet_id", "post_id", "vote_id", "type", "species",
    "status", "review_status", "message_type", "target_type", "is_read"
)
$systemTimes = @("created_at", "updated_at", "published_at", "read_at", "finished_at", "handled_at")

foreach ($row in $list.rows) {
    if (-not $tableConfig.ContainsKey($row.tableName)) {
        continue
    }
    $detail = Invoke-RestMethod -Uri "$BaseUrl/tool/gen/$($row.tableId)" -Headers $headers
    $table = $detail.data.info
    $config = $tableConfig[$row.tableName]
    $table.className = $config[0]
    $table.functionName = $config[1]
    $table.businessName = $config[2]
    $table.packageName = "com.ruoyi.pets"
    $table.moduleName = "pets"
    $table.tplCategory = "crud"
    $table.genType = "0"
    $table.tree = $false
    $table.crud = $true
    $table.sub = $false

    foreach ($column in $detail.data.rows) {
        $name = $column.columnName
        $column.query = [bool]($queryFields -contains $name)
        $column.list = $name -notin @("payload", "config_json", "provider_trace_id")
        $column.insert = $name -ne "id" -and $name -notin $systemTimes
        $column.edit = $name -ne "id" -and $name -notin $systemTimes
        $column.required = $name -in @(
            "name", "species", "breed", "gender", "type", "title", "content",
            "card_type", "question", "message_type", "target_type", "reason"
        )
        $dictKey = "$($row.tableName).$name"
        $dictType = @{
            "pets.species" = "pets_species"
            "pets.gender" = "pets_gender"
            "pets.visibility" = "pets_visibility"
            "pets.status" = "pets_pet_status"
            "pet_care_records.type" = "pets_care_type"
            "posts.card_type" = "pets_card_type"
            "posts.review_status" = "pets_review_status"
            "media_files.storage_type" = "pets_storage_type"
            "media_files.status" = "pets_media_status"
            "votes.status" = "pets_vote_status"
            "messages.message_type" = "pets_message_type"
            "audit_tasks.machine_status" = "pets_audit_machine_status"
            "audit_tasks.human_status" = "pets_audit_human_status"
            "audit_tasks.target_type" = "pets_review_target_type"
            "reports.target_type" = "pets_review_target_type"
            "reports.status" = "pets_report_status"
            "pet_avatar_configs.render_status" = "pets_avatar_render_status"
            "media_cleanup_tasks.status" = "pets_cleanup_status"
        }
        if ($dictType.ContainsKey($dictKey)) {
            $column | Add-Member -NotePropertyName htmlType -NotePropertyValue "select" -Force
            $column | Add-Member -NotePropertyName dictType -NotePropertyValue $dictType[$dictKey] -Force
        } elseif ($name -match "(_url|avatar_url)$") {
            $column | Add-Member -NotePropertyName htmlType -NotePropertyValue "imageUpload" -Force
        } elseif ($name -match "(_json|payload|personality|frame_urls)$") {
            $column | Add-Member -NotePropertyName htmlType -NotePropertyValue "textarea" -Force
        }
    }

    $body = $table | ConvertTo-Json -Depth 20
    $result = Invoke-RestMethod -Method Put -Uri "$BaseUrl/tool/gen" `
        -Headers $headers -ContentType "application/json" -Body $body
    if ($result.code -ne 200) {
        throw "Failed to save generator config: $($row.tableName), code=$($result.code)"
    }

    $preview = Invoke-RestMethod -Uri "$BaseUrl/tool/gen/preview/$($row.tableId)" -Headers $headers
    if ($preview.code -ne 200 -or $null -eq $preview.data) {
        throw "Failed to preview generated code: $($row.tableName)"
    }
    Write-Output "configured and previewed: $($row.tableName) -> $($config[0])"
}
