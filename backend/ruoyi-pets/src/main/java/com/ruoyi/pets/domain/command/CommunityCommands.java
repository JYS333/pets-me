package com.ruoyi.pets.domain.command;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public final class CommunityCommands
{
    private CommunityCommands()
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PostImageCommand(@NotBlank String fileId)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreatePostCommand(
            @Size(max = 1000) String content,
            @NotNull @Size(min = 1, max = 9) List<@Valid PostImageCommand> images,
            String petId,
            String petSpecies)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateVoteOptionCommand(
            @NotBlank @Size(max = 30) String text,
            String imageFileId)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateVoteCommand(
            @NotBlank @Size(max = 100) String question,
            @NotNull @Size(min = 2, max = 4) List<@Valid CreateVoteOptionCommand> options,
            @NotNull Integer durationHours,
            String petId,
            String petSpecies)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParticipateVoteCommand(
            @NotBlank String optionId,
            @NotBlank @Size(max = 200) String reason)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateReportCommand(
            @NotBlank String targetType,
            @NotBlank String targetId,
            @NotBlank @Size(max = 64) String reason,
            @Size(max = 500) String detail)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SavePetCommand(
            @NotBlank @Size(max = 20) String name,
            @NotBlank String species,
            @NotBlank @Size(max = 30) String breed,
            @NotBlank String gender,
            LocalDate birthday,
            LocalDate homeDate,
            Boolean neutered,
            @Size(max = 10) List<@Size(max = 12) String> personality,
            String visibility)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateCareRecordCommand(
            @NotBlank String type,
            @NotBlank @Size(max = 64) String title,
            @Size(max = 128) String productName,
            @NotNull LocalDate happenedAt,
            LocalDate nextDueAt)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record SaveAvatarCommand(
            @NotBlank String baseId,
            @NotBlank String coatColor,
            @NotBlank String patternId,
            String patternColor,
            @NotBlank String eyeColor,
            @NotBlank String pawColor,
            @NotBlank String tail)
    {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReadMessagesCommand(@NotBlank String type)
    {
    }

    public record PageQuery(String cursor, Integer limit)
    {
    }
}
