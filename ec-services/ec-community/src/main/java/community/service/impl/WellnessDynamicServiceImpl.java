package community.service.impl;

import community.mapper.WellnessDynamicCommentMapper;
import community.mapper.WellnessDynamicMapper;
import community.mapper.WellnessDynamicResourceMapper;
import community.model.dto.WellnessDynamicCommentPageQueryDTO;
import community.model.dto.WellnessDynamicCommentSaveDTO;
import community.model.dto.WellnessDynamicPageQueryDTO;
import community.model.dto.WellnessDynamicPublishDTO;
import community.model.entity.WellnessDynamic;
import community.model.entity.WellnessDynamicComment;
import community.model.entity.WellnessDynamicResource;
import community.model.vo.WellnessDynamicCommentPageVO;
import community.model.vo.WellnessDynamicCommentVO;
import community.model.vo.WellnessDynamicPageVO;
import community.model.vo.WellnessDynamicVO;
import community.service.WellnessDynamicService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WellnessDynamicServiceImpl implements WellnessDynamicService {

    private final WellnessDynamicMapper wellnessDynamicMapper;
    private final WellnessDynamicResourceMapper wellnessDynamicResourceMapper;
    private final WellnessDynamicCommentMapper wellnessDynamicCommentMapper;

    @Override
    @Transactional
    public WellnessDynamicVO publish(WellnessDynamicPublishDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (!StringUtils.hasText(dto.getContent())) {
            throw new IllegalArgumentException("content 不能为空");
        }
        validateDynamicType(dto.getDynamicType());

        WellnessDynamic dynamic = new WellnessDynamic();
        dynamic.setUserId(dto.getUserId());
        dynamic.setContent(dto.getContent());
        dynamic.setCoverUrl(dto.getCoverUrl());
        dynamic.setDynamicType(dto.getDynamicType());
        wellnessDynamicMapper.insert(dynamic);

        if (dto.getResources() != null) {
            for (WellnessDynamicPublishDTO.WellnessDynamicResourceDTO r : dto.getResources()) {
                if (r == null || r.getResourceType() == null || !StringUtils.hasText(r.getUrl())) {
                    continue;
                }
                WellnessDynamicResource resource = new WellnessDynamicResource();
                resource.setDynamicId(dynamic.getId());
                resource.setResourceType(r.getResourceType());
                resource.setUrl(r.getUrl());
                wellnessDynamicResourceMapper.insert(resource);
            }
        }

        return detail(dynamic.getId());
    }

    @Override
    public WellnessDynamicPageVO page(WellnessDynamicPageQueryDTO dto) {
        long pageNo = dto == null || dto.getPage() == null || dto.getPage() < 1 ? 1 : dto.getPage();
        long size = dto == null || dto.getSize() == null || dto.getSize() < 1 ? 10 : dto.getSize();

        Page<WellnessDynamic> page = new Page<>(pageNo, size);
        Page<WellnessDynamic> result = wellnessDynamicMapper.selectPage(page, new LambdaQueryWrapper<WellnessDynamic>()
                .eq(dto != null && dto.getDynamicType() != null, WellnessDynamic::getDynamicType, dto.getDynamicType())
                .isNull(WellnessDynamic::getDeletedAt)
                .eq(WellnessDynamic::getStatus, 1)
                .orderByDesc(WellnessDynamic::getCreatedAt)
                .orderByDesc(WellnessDynamic::getId));

        List<Long> dynamicIds = result.getRecords().stream().map(WellnessDynamic::getId).toList();
        List<WellnessDynamicResource> allResources = dynamicIds.isEmpty()
                ? List.of()
                : wellnessDynamicResourceMapper.selectList(new LambdaQueryWrapper<WellnessDynamicResource>()
                        .in(WellnessDynamicResource::getDynamicId, dynamicIds)
                        .isNull(WellnessDynamicResource::getDeletedAt)
                        .orderByAsc(WellnessDynamicResource::getId));

        return WellnessDynamicPageVO.builder()
                .page(result.getCurrent())
                .size(result.getSize())
                .total(result.getTotal())
                .pages(result.getPages())
                .records(result.getRecords().stream().map(dynamic -> {
                    List<WellnessDynamicResource> resources = allResources.stream()
                            .filter(r -> dynamic.getId().equals(r.getDynamicId()))
                            .toList();
                    return WellnessDynamicPageVO.ItemVO.builder()
                            .id(dynamic.getId())
                            .userId(dynamic.getUserId())
                            .content(dynamic.getContent())
                            .coverUrl(dynamic.getCoverUrl())
                            .dynamicType(dynamic.getDynamicType())
                            .dynamicTypeText(dynamicTypeText(dynamic.getDynamicType()))
                            .resourceCount(resources.size())
                            .firstResourceUrl(resources.isEmpty() ? null : resources.get(0).getUrl())
                            .createdAt(dynamic.getCreatedAt())
                            .build();
                }).toList())
                .build();
    }

    @Override
    public WellnessDynamicVO detail(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id 不能为空");
        }
        WellnessDynamic dynamic = wellnessDynamicMapper.selectOne(new LambdaQueryWrapper<WellnessDynamic>()
                .eq(WellnessDynamic::getId, id)
                .isNull(WellnessDynamic::getDeletedAt)
                .last("LIMIT 1"));
        if (dynamic == null) {
            throw new IllegalArgumentException("动态不存在");
        }

        List<WellnessDynamicResource> resources = wellnessDynamicResourceMapper.selectList(new LambdaQueryWrapper<WellnessDynamicResource>()
                .eq(WellnessDynamicResource::getDynamicId, id)
                .isNull(WellnessDynamicResource::getDeletedAt)
                .orderByAsc(WellnessDynamicResource::getId));

        return toVO(dynamic, resources);
    }

    @Override
    @Transactional
    public WellnessDynamicVO delete(Long id, Long userId) {
        if (id == null) {
            throw new IllegalArgumentException("id 不能为空");
        }
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        WellnessDynamic dynamic = wellnessDynamicMapper.selectOne(new LambdaQueryWrapper<WellnessDynamic>()
                .eq(WellnessDynamic::getId, id)
                .isNull(WellnessDynamic::getDeletedAt)
                .last("LIMIT 1"));
        if (dynamic == null) {
            throw new IllegalArgumentException("动态不存在");
        }
        if (!userId.equals(dynamic.getUserId())) {
            throw new IllegalArgumentException("只能删除自己的动态");
        }
        dynamic.setDeletedAt(LocalDateTime.now());
        dynamic.setStatus(0);
        wellnessDynamicMapper.updateById(dynamic);
        return toVO(dynamic, List.of());
    }

    @Override
    @Transactional
    public WellnessDynamicCommentVO comment(WellnessDynamicCommentSaveDTO dto) {
        if (dto == null || dto.getDynamicId() == null) {
            throw new IllegalArgumentException("dynamicId 不能为空");
        }
        if (dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        if (!StringUtils.hasText(dto.getContent())) {
            throw new IllegalArgumentException("content 不能为空");
        }

        WellnessDynamic dynamic = wellnessDynamicMapper.selectOne(new LambdaQueryWrapper<WellnessDynamic>()
                .eq(WellnessDynamic::getId, dto.getDynamicId())
                .isNull(WellnessDynamic::getDeletedAt)
                .eq(WellnessDynamic::getStatus, 1)
                .last("LIMIT 1"));
        if (dynamic == null) {
            throw new IllegalArgumentException("动态不存在");
        }

        if (dto.getParentId() != null) {
            WellnessDynamicComment parent = wellnessDynamicCommentMapper.selectOne(new LambdaQueryWrapper<WellnessDynamicComment>()
                    .eq(WellnessDynamicComment::getId, dto.getParentId())
                    .eq(WellnessDynamicComment::getDynamicId, dto.getDynamicId())
                    .isNull(WellnessDynamicComment::getDeletedAt)
                    .eq(WellnessDynamicComment::getStatus, 1)
                    .last("LIMIT 1"));
            if (parent == null) {
                throw new IllegalArgumentException("父评论不存在");
            }
        }

        WellnessDynamicComment comment = new WellnessDynamicComment();
        comment.setDynamicId(dto.getDynamicId());
        comment.setUserId(dto.getUserId());
        comment.setParentId(dto.getParentId());
        comment.setContent(dto.getContent());
        wellnessDynamicCommentMapper.insert(comment);

        return WellnessDynamicCommentVO.builder()
                .id(comment.getId())
                .dynamicId(comment.getDynamicId())
                .userId(comment.getUserId())
                .parentId(comment.getParentId())
                .content(comment.getContent())
                .status(comment.getStatus())
                .createdAt(comment.getCreatedAt())
                .build();
    }

    @Override
    public WellnessDynamicCommentPageVO commentPage(WellnessDynamicCommentPageQueryDTO dto) {
        if (dto == null || dto.getDynamicId() == null) {
            throw new IllegalArgumentException("dynamicId 不能为空");
        }
        long pageNo = dto.getPage() == null || dto.getPage() < 1 ? 1 : dto.getPage();
        long size = dto.getSize() == null || dto.getSize() < 1 ? 10 : dto.getSize();

        Page<WellnessDynamicComment> page = new Page<>(pageNo, size);
        Page<WellnessDynamicComment> result = wellnessDynamicCommentMapper.selectPage(page, new LambdaQueryWrapper<WellnessDynamicComment>()
                .eq(WellnessDynamicComment::getDynamicId, dto.getDynamicId())
                .isNull(WellnessDynamicComment::getDeletedAt)
                .eq(WellnessDynamicComment::getStatus, 1)
                .orderByAsc(WellnessDynamicComment::getParentId)
                .orderByAsc(WellnessDynamicComment::getCreatedAt));

        return WellnessDynamicCommentPageVO.builder()
                .page(result.getCurrent())
                .size(result.getSize())
                .total(result.getTotal())
                .pages(result.getPages())
                .records(result.getRecords().stream().map(c -> WellnessDynamicCommentPageVO.ItemVO.builder()
                        .id(c.getId())
                        .dynamicId(c.getDynamicId())
                        .userId(c.getUserId())
                        .parentId(c.getParentId())
                        .content(c.getContent())
                        .status(c.getStatus())
                        .createdAt(c.getCreatedAt())
                        .build()).toList())
                .build();
    }

    private WellnessDynamicVO toVO(WellnessDynamic dynamic, List<WellnessDynamicResource> resources) {
        return WellnessDynamicVO.builder()
                .id(dynamic.getId())
                .userId(dynamic.getUserId())
                .content(dynamic.getContent())
                .coverUrl(dynamic.getCoverUrl())
                .dynamicType(dynamic.getDynamicType())
                .dynamicTypeText(dynamicTypeText(dynamic.getDynamicType()))
                .resources(resources.stream().map(r -> WellnessDynamicVO.ResourceVO.builder()
                        .id(r.getId())
                        .resourceType(r.getResourceType())
                        .resourceTypeText(resourceTypeText(r.getResourceType()))
                        .url(r.getUrl())
                        .build()).toList())
                .createdAt(dynamic.getCreatedAt())
                .build();
    }

    private void validateDynamicType(Integer dynamicType) {
        if (dynamicType == null || dynamicType < 1 || dynamicType > 4) {
            throw new IllegalArgumentException("dynamicType 必须在 1~4 之间");
        }
    }

    private String dynamicTypeText(Integer dynamicType) {
        return switch (dynamicType) {
            case 1 -> "图文";
            case 2 -> "视频";
            case 3 -> "纯文字";
            case 4 -> "音频";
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
