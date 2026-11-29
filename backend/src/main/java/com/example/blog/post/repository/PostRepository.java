package com.example.blog.post.repository;

import com.example.blog.common.PageResponse;
import com.example.blog.post.model.Post;

import java.util.List;
import java.util.Optional;

public interface PostRepository {
    List<Post> findAll();

    PageResponse<Post> search(String keyword, String category, String tag, boolean publishedOnly, int page, int size);

    List<String> findCategories();

    List<String> findTags();

    Optional<Post> findById(Long id);

    Optional<Post> findBySlug(String slug);

    Post save(Post post);

    Post incrementViewCount(Long id);

    void deleteById(Long id);
}
