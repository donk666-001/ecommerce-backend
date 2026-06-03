package community.service.impl;

import community.mapper.WellnessNoteCommentMapper;
import community.mapper.WellnessNoteMapper;
import community.mapper.WellnessNoteResourceMapper;
import community.model.dto.WellnessNoteCommentPageQueryDTO;
import community.model.dto.WellnessNoteCommentSaveDTO;
import community.model.dto.WellnessNoteOtherPageQueryDTO;
import community.model.dto.WellnessNotePageQueryDTO;
import community.model.dto.WellnessNotePublishDTO;
import community.model.entity.WellnessNote;
import community.model.entity.WellnessNoteComment;
import community.model.entity.WellnessNoteResource;
import community.model.vo.WellnessNoteCommentPageVO;
import community.model.vo.WellnessNoteCommentVO;
import community.model.vo.WellnessNotePageVO;
import community.model.vo.WellnessNoteVO;
import community.service.WellnessNoteService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WellnessNoteServiceImpl implements WellnessNoteService {

    private final WellnessNoteMapper wellnessNoteMapper;
    private final WellnessNoteResourceMapper wellnessNoteResourceMapper;
    private final WellnessNoteCommentMapper wellnessNoteCommentMapper;

    @Override
    @Transactional
    public WellnessNoteVO publish(WellnessNotePublishDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (!StringUtils.hasText(dto.getTitle())) {
            throw new IllegalArgumentException("title 不能为空");
        }
        if (!StringUtils.hasText(dto.getContent())) {
            throw new IllegalArgumentException("content 不能为空");
        }
        validateNoteType(dto.getNoteType());

        WellnessNote note = new WellnessNote();
        note.setUserId(dto.getUserId());
        note.setTitle(dto.getTitle());
        note.setContent(dto.getContent());
        note.setCoverUrl(dto.getCoverUrl());
        note.setNoteType(dto.getNoteType());
        wellnessNoteMapper.insert(note);

        if (dto.getResources() != null) {
            for (WellnessNotePublishDTO.WellnessNoteResourceDTO r : dto.getResources()) {
                if (r == null || r.getResourceType() == null || !StringUtils.hasText(r.getUrl())) {
                    continue;
                }
                WellnessNoteResource res = new WellnessNoteResource();
                res.setNoteId(note.getId());
                res.setResourceType(r.getResourceType());
                res.setUrl(r.getUrl());
                wellnessNoteResourceMapper.insert(res);
            }
        }

        return buildNoteVO(note);
    }

    @Override
    public WellnessNotePageVO page(WellnessNotePageQueryDTO dto) {
        return doPage(dto == null ? null : dto.getNoteType(), null, dto == null ? 1L : dto.getPage(), dto == null ? 10L : dto.getSize());
    }

    @Override
    public WellnessNotePageVO pageOthers(WellnessNoteOtherPageQueryDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        return doPage(dto.getNoteType(), dto.getUserId(), dto.getPage(), dto.getSize());
    }

    @Override
    public WellnessNoteVO detail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id 不能为空");
        }
        WellnessNote note = wellnessNoteMapper.selectOne(new LambdaQueryWrapper<WellnessNote>()
                .eq(WellnessNote::getId, id)
                .isNull(WellnessNote::getDeletedAt)
                .last("LIMIT 1"));
        if (note == null) {
            throw new IllegalArgumentException("笔记不存在");
        }
        return buildNoteVO(note);
    }

    @Override
    public WellnessNoteCommentPageVO commentPage(WellnessNoteCommentPageQueryDTO dto) {
        if (dto == null || dto.getNoteId() == null) {
            throw new IllegalArgumentException("noteId 不能为空");
        }
        long pageNo = dto.getPage() == null || dto.getPage() < 1 ? 1 : dto.getPage();
        long size = dto.getSize() == null || dto.getSize() < 1 ? 10 : dto.getSize();

        Page<WellnessNoteComment> page = new Page<>(pageNo, size);
        Page<WellnessNoteComment> result = wellnessNoteCommentMapper.selectPage(page, new LambdaQueryWrapper<WellnessNoteComment>()
                .eq(WellnessNoteComment::getNoteId, dto.getNoteId())
                .isNull(WellnessNoteComment::getDeletedAt)
                .eq(WellnessNoteComment::getStatus, 1)
                .orderByAsc(WellnessNoteComment::getParentId)
                .orderByAsc(WellnessNoteComment::getCreatedAt));

        return WellnessNoteCommentPageVO.builder()
                .page(result.getCurrent())
                .size(result.getSize())
                .total(result.getTotal())
                .pages(result.getPages())
                .records(result.getRecords().stream().map(c -> WellnessNoteCommentPageVO.ItemVO.builder()
                        .id(c.getId())
                        .noteId(c.getNoteId())
                        .userId(c.getUserId())
                        .parentId(c.getParentId())
                        .content(c.getContent())
                        .status(c.getStatus())
                        .createdAt(c.getCreatedAt())
                        .build()).toList())
                .build();
    }

    @Override
    @Transactional
    public WellnessNoteCommentVO comment(WellnessNoteCommentSaveDTO dto) {
        if (dto == null || dto.getNoteId() == null) {
            throw new IllegalArgumentException("noteId 不能为空");
        }
        if (dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (!StringUtils.hasText(dto.getContent())) {
            throw new IllegalArgumentException("content 不能为空");
        }

        WellnessNote note = wellnessNoteMapper.selectOne(new LambdaQueryWrapper<WellnessNote>()
                .eq(WellnessNote::getId, dto.getNoteId())
                .isNull(WellnessNote::getDeletedAt)
                .last("LIMIT 1"));
        if (note == null) {
            throw new IllegalArgumentException("笔记不存在");
        }

        if (dto.getParentId() != null) {
            WellnessNoteComment parent = wellnessNoteCommentMapper.selectOne(new LambdaQueryWrapper<WellnessNoteComment>()
                    .eq(WellnessNoteComment::getId, dto.getParentId())
                    .eq(WellnessNoteComment::getNoteId, dto.getNoteId())
                    .isNull(WellnessNoteComment::getDeletedAt)
                    .eq(WellnessNoteComment::getStatus, 1)
                    .last("LIMIT 1"));
            if (parent == null) {
                throw new IllegalArgumentException("父评论不存在");
            }
        }

        WellnessNoteComment comment = new WellnessNoteComment();
        comment.setNoteId(dto.getNoteId());
        comment.setUserId(dto.getUserId());
        comment.setParentId(dto.getParentId());
        comment.setContent(dto.getContent());
        wellnessNoteCommentMapper.insert(comment);

        return toCommentVO(comment);
    }

    @Override
    @Transactional
    public WellnessNoteCommentVO deleteComment(Long id, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("id 不能为空");
        }
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        WellnessNoteComment comment = wellnessNoteCommentMapper.selectOne(new LambdaQueryWrapper<WellnessNoteComment>()
                .eq(WellnessNoteComment::getId, id)
                .isNull(WellnessNoteComment::getDeletedAt)
                .last("LIMIT 1"));
        if (comment == null) {
            throw new IllegalArgumentException("评论不存在");
        }
        if (!userId.equals(comment.getUserId())) {
            throw new IllegalArgumentException("只能删除自己的评论");
        }
        comment.setStatus(0);
        comment.setDeletedAt(java.time.LocalDateTime.now());
        wellnessNoteCommentMapper.updateById(comment);
        return toCommentVO(comment);
    }

    private WellnessNoteCommentVO toCommentVO(WellnessNoteComment comment) {
        return WellnessNoteCommentVO.builder()
                .id(comment.getId())
                .noteId(comment.getNoteId())
                .userId(comment.getUserId())
                .parentId(comment.getParentId())
                .content(comment.getContent())
                .status(comment.getStatus())
                .createdAt(comment.getCreatedAt())
                .build();
    }

    private WellnessNotePageVO doPage(Integer noteType, Long excludeUserId, Long pageNoRaw, Long sizeRaw) {
        long pageNo = pageNoRaw == null || pageNoRaw < 1 ? 1 : pageNoRaw;
        long size = sizeRaw == null || sizeRaw < 1 ? 10 : sizeRaw;

        Page<WellnessNote> page = new Page<>(pageNo, size);
        LambdaQueryWrapper<WellnessNote> qw = new LambdaQueryWrapper<WellnessNote>()
                .eq(noteType != null, WellnessNote::getNoteType, noteType)
                .ne(excludeUserId != null, WellnessNote::getUserId, excludeUserId)
                .isNull(WellnessNote::getDeletedAt)
                .orderByDesc(WellnessNote::getCreatedAt)
                .orderByDesc(WellnessNote::getId);
        Page<WellnessNote> result = wellnessNoteMapper.selectPage(page, qw);

        List<Long> noteIds = result.getRecords().stream().map(WellnessNote::getId).toList();
        List<WellnessNoteResource> allResources = noteIds.isEmpty()
                ? List.of()
                : wellnessNoteResourceMapper.selectList(new LambdaQueryWrapper<WellnessNoteResource>()
                        .in(WellnessNoteResource::getNoteId, noteIds)
                        .isNull(WellnessNoteResource::getDeletedAt)
                        .orderByAsc(WellnessNoteResource::getId));

        return WellnessNotePageVO.builder()
                .page(result.getCurrent())
                .size(result.getSize())
                .total(result.getTotal())
                .pages(result.getPages())
                .records(result.getRecords().stream().map(note -> {
                    List<WellnessNoteResource> resources = allResources.stream()
                            .filter(r -> note.getId().equals(r.getNoteId()))
                            .toList();
                    String summary = buildSummary(note.getContent());
                    return WellnessNotePageVO.ItemVO.builder()
                            .id(note.getId())
                            .userId(note.getUserId())
                            .title(note.getTitle())
                            .coverUrl(note.getCoverUrl())
                            .noteType(note.getNoteType())
                            .noteTypeText(noteTypeText(note.getNoteType()))
                            .summary(summary)
                            .resourceCount(resources.size())
                            .firstResourceUrl(resources.isEmpty() ? null : resources.get(0).getUrl())
                            .createdAt(note.getCreatedAt())
                            .build();
                }).toList())
                .build();
    }

    private WellnessNoteVO buildNoteVO(WellnessNote note) {
        List<WellnessNoteResource> resources = wellnessNoteResourceMapper.selectList(new LambdaQueryWrapper<WellnessNoteResource>()
                .eq(WellnessNoteResource::getNoteId, note.getId())
                .isNull(WellnessNoteResource::getDeletedAt)
                .orderByAsc(WellnessNoteResource::getId));

        return WellnessNoteVO.builder()
                .id(note.getId())
                .userId(note.getUserId())
                .title(note.getTitle())
                .content(note.getContent())
                .coverUrl(note.getCoverUrl())
                .noteType(note.getNoteType())
                .noteTypeText(noteTypeText(note.getNoteType()))
                .resources(resources.stream().map(r -> WellnessNoteVO.ResourceVO.builder()
                        .id(r.getId())
                        .resourceType(r.getResourceType())
                        .resourceTypeText(resourceTypeText(r.getResourceType()))
                        .url(r.getUrl())
                        .build()).toList())
                .createdAt(note.getCreatedAt())
                .build();
    }

    private String buildSummary(String content) {
        if (content == null) return "";
        return content.length() <= 80 ? content : content.substring(0, 80) + "...";
    }

    private void validateNoteType(Integer noteType) {
        if (noteType == null || noteType < 1 || noteType > 6) {
            throw new IllegalArgumentException("noteType 必须在 1~6 之间");
        }
    }

    private String noteTypeText(Integer noteType) {
        return switch (noteType) {
            case 1 -> "食疗药膳";
            case 2 -> "作息调理";
            case 3 -> "运动养生";
            case 4 -> "情志疏导";
            case 5 -> "节气养生";
            case 6 -> "中医妙招";
            default -> "未知";
        };
    }

    private String resourceTypeText(Integer resourceType) {
        return switch (resourceType) {
            case 1 -> "图片";
            case 2 -> "视频";
            case 3 -> "音频";
            default -> "未知";
        };
    }
}
