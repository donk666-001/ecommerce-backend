package cn.ppsnav.content.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * 经期记录明细表。
 * 对应数据库表：menstrual_record_item
 * 用于存储单次经期记录的多条身体状态明细。
 */
@Data
@Entity
@Table(name = "menstrual_record_item", indexes = {
        @Index(name = "idx_mri_record_id", columnList = "record_id"),
        @Index(name = "idx_mri_body_status", columnList = "body_status")
})
@TableName("menstrual_record_item")
public class MenstrualRecordItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "record_id", nullable = false)
    private Long recordId;

    @Column(name = "body_status", nullable = false)
    private Integer bodyStatus;

    @Column(name = "pain_level", nullable = false)
    private Integer painLevel;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
