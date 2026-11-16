package com.ruoyi.pets.domain.result;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CommunityResponses
{
    private CommunityResponses()
    {
    }

    public record Stats(long postCount, long likeCount, long createdVoteCount)
    {
    }

    public record User(String id, String nickname, String avatarUrl, String bio, Stats stats)
    {
    }

    public record Author(String id, String nickname, String avatarUrl)
    {
    }

    public record CursorPage<T>(List<T> list, String nextCursor, boolean hasMore)
    {
    }

    public record Media(
            String fileId,
            String url,
            int width,
            int height,
            String mime,
            long size,
            String status)
    {
    }

    public record PostImageView(String fileId, String url, int width, int height, int sort)
    {
    }

    public record PetCard(String id, String name, String species, String breed, String avatarUrl)
    {
    }

    public record VoteOptionView(String id, String text, String imageUrl, int voteCount)
    {
    }

    public record VoteView(
            String id,
            String question,
            List<VoteOptionView> options,
            long reasonCount,
            Author author,
            String species,
            OffsetDateTime createdAt,
            OffsetDateTime endsAt,
            boolean hasVoted,
            String selectedOptionId,
            int totalVotes)
    {
    }

    public record PostView(
            String id,
            String cardType,
            int span,
            String content,
            String coverUrl,
            Integer imageWidth,
            Integer imageHeight,
            String species,
            String petId,
            Author author,
            int likeCount,
            boolean isLiked,
            OffsetDateTime createdAt,
            String reviewStatus,
            List<PostImageView> images,
            PetCard pet,
            VoteView vote,
            List<Reason> reasons)
    {
    }

    public record Reason(
            String id,
            String voteId,
            String optionId,
            String optionText,
            String reason,
            Author user,
            OffsetDateTime createdAt)
    {
    }

    public record LikeState(boolean isLiked, int likeCount)
    {
    }

    public record Success(boolean success)
    {
    }

    public record DeleteResult(boolean success, boolean cleanupPending)
    {
    }

    public record ReportResult(String id, String status, OffsetDateTime createdAt)
    {
    }

    public record Reminder(String nextCareDate, String status, String label)
    {
    }

    public record PetProfile(
            String id,
            String name,
            String species,
            String breed,
            String gender,
            LocalDate birthday,
            LocalDate homeDate,
            Boolean neutered,
            List<String> personality,
            String avatarUrl,
            String visibility,
            boolean canEdit,
            Reminder reminder)
    {
    }

    public record CareRecord(
            String id,
            String petId,
            String type,
            String title,
            String productName,
            LocalDate happenedAt,
            LocalDate nextDueAt)
    {
    }

    public record TimelineItem(
            String id,
            String petId,
            OffsetDateTime happenedAt,
            String content,
            String imageUrl)
    {
    }

    public record Milestone(
            String id,
            String petId,
            String type,
            LocalDate happenedAt,
            String title,
            String description,
            String imageUrl)
    {
    }

    public record ManifestAsset(String id, String name, String species, String value, String breedId)
    {
    }

    public record ManifestBase(
            String id,
            String name,
            String species,
            String previewUrl,
            String imageUrl)
    {
    }

    public record Manifest(
            String version,
            List<ManifestBase> bases,
            List<ManifestAsset> coatColors,
            List<ManifestAsset> patterns,
            List<ManifestAsset> eyeColors,
            List<ManifestAsset> pawColors,
            List<ManifestAsset> tails)
    {
    }

    public record AvatarConfig(
            String baseId,
            String coatColor,
            String patternId,
            String patternColor,
            String eyeColor,
            String pawColor,
            String tail)
    {
    }

    public record AvatarResult(
            String taskId,
            String renderStatus,
            String staticImageUrl,
            List<String> frameUrls,
            AvatarConfig config)
    {
    }

    public record Message(
            String id,
            String type,
            String title,
            String body,
            OffsetDateTime createdAt,
            boolean isRead)
    {
    }

    public record Session(boolean valid, boolean phoneBound, OffsetDateTime expiresAt)
    {
    }
}
