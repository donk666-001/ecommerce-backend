package cn.ppsnav.consult.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 咨询消息实体
 */
@Data
@Entity
@Table(name = "consult_message")
@TableName(value = "consult_message", autoResultMap = true)
public class ConsultMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "session_id", nullable = false)
    @TableField("session_id")
    private Long sessionId;

    /** 发送方类型：user / ai / expert / system */
    @Column(name = "sender_type", nullable = false, length = 10)
    @TableField("sender_type")
    private String senderType;

    /** 发送方 ID（ai/system 时为 null） */
    @Column(name = "sender_id")
    @TableField("sender_id")
    private Long senderId;

    /** 内容类型：text / ai_summary / system_event */
    @Column(name = "content_type", nullable = false, length = 20)
    @TableField("content_type")
    private String contentType = "text";

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    /** 系统事件元数据（JSON），如 {event: "transfer_request"} */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "meta", columnDefinition = "json")
    @TableField(value = "meta", typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> meta;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    @TableField("created_at")
    private LocalDateTime createdAt;
}
