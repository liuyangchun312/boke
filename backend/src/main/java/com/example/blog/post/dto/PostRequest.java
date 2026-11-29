package com.example.blog.post.dto;

import com.example.blog.post.model.PostStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class PostRequest {
    @NotBlank
    @Size(max = 255)
    private String title;
    @Size(max = 255)
    private String slug;
    @Size(max = 1000)
    private String excerpt;
    @NotBlank
    @Size(max = 20000)
    private String content;
    @NotBlank
    @Size(max = 100)
    private String category;
    @Size(max = 30)
    private List<@Size(max = 100) String> tags = new ArrayList<>();
    @Size(max = 1000)
    private String coverImage;
    @NotNull
    private PostStatus status = PostStatus.DRAFT;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getExcerpt() { return excerpt; }
    public void setExcerpt(String excerpt) { this.excerpt = excerpt; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags == null ? new ArrayList<>() : tags; }
    public String getCoverImage() { return coverImage; }
    public void setCoverImage(String coverImage) { this.coverImage = coverImage; }
    public PostStatus getStatus() { return status; }
    public void setStatus(PostStatus status) { this.status = status; }
}
