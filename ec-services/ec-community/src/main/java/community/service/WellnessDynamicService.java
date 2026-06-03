package community.service;

import community.model.dto.WellnessDynamicCommentPageQueryDTO;
import community.model.dto.WellnessDynamicCommentSaveDTO;
import community.model.dto.WellnessDynamicPageQueryDTO;
import community.model.dto.WellnessDynamicPublishDTO;
import community.model.vo.WellnessDynamicCommentPageVO;
import community.model.vo.WellnessDynamicCommentVO;
import community.model.vo.WellnessDynamicPageVO;
import community.model.vo.WellnessDynamicVO;

public interface WellnessDynamicService {
    WellnessDynamicVO publish(WellnessDynamicPublishDTO dto);

    WellnessDynamicPageVO page(WellnessDynamicPageQueryDTO dto);

    WellnessDynamicVO detail(Long id);

    WellnessDynamicVO delete(Long id, Long userId);

    WellnessDynamicCommentVO comment(WellnessDynamicCommentSaveDTO dto);

    WellnessDynamicCommentPageVO commentPage(WellnessDynamicCommentPageQueryDTO dto);
}
