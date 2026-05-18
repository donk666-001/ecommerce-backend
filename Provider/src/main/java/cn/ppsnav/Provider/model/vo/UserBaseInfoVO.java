package cn.ppsnav.Provider.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 用户基础信息视图对象
 * 用于向前端展示用户基本信息（不包含敏感数据如密码）
 */
@Data
@Accessors(chain = true)
@Schema(description = "用户基础信息")
public class UserBaseInfoVO {
    
    @Schema(description = "用户ID", example = "1")
    private Long id;
    
    @Schema(description = "用户名/账号", example = "user1")
    private String username;
    
    @Schema(description = "昵称", example = "小明")
    private String nickname;
}
