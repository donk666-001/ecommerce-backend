package community.service;

import community.model.dto.WellnessNoteCommentPageQueryDTO;
import community.model.dto.WellnessNoteCommentSaveDTO;
import community.model.dto.WellnessNoteOtherPageQueryDTO;
import community.model.dto.WellnessNotePageQueryDTO;
import community.model.dto.WellnessNotePublishDTO;
import community.model.vo.WellnessNoteCommentPageVO;
import community.model.vo.WellnessNoteCommentVO;
import community.model.vo.WellnessNotePageVO;
import community.model.vo.WellnessNoteVO;

public interface WellnessNoteService {
    WellnessNoteVO publish(WellnessNotePublishDTO dto);

    WellnessNotePageVO page(WellnessNotePageQueryDTO dto);

    WellnessNotePageVO pageOthers(WellnessNoteOtherPageQueryDTO dto);

    WellnessNoteVO detail(Long id);

    WellnessNoteCommentPageVO commentPage(WellnessNoteCommentPageQueryDTO dto);

    WellnessNoteCommentVO comment(WellnessNoteCommentSaveDTO dto);

    WellnessNoteCommentVO deleteComment(Long id, Long userId);
}
