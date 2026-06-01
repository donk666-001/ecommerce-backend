package cn.ppsnav.content.service;

import cn.ppsnav.content.model.dto.PsychologicalScaleTestSubmitDTO;
import cn.ppsnav.content.model.vo.PsychologicalScaleLatestVO;
import cn.ppsnav.content.model.vo.PsychologicalScaleQuestionVO;
import cn.ppsnav.content.model.vo.PsychologicalScaleTestResultVO;

import java.util.List;

public interface PsychologicalScaleService {
    List<PsychologicalScaleQuestionVO> listQuestions(String scaleCode);

    PsychologicalScaleTestResultVO submitTest(String scaleCode, PsychologicalScaleTestSubmitDTO dto);

    PsychologicalScaleLatestVO getLatest(String scaleCode, Long userId);

    PsychologicalScaleLatestVO getLatestByUserId(Long userId);

    List<PsychologicalScaleLatestVO> getHistory(String scaleCode, Long userId);
}
