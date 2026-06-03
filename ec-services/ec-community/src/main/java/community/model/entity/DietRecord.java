package community.model.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 饮食记录表。
 * 对应数据库表：diet_record
 * 记录用户早餐/晚餐内容、饮食类型和卡路里。
 */
@Data
@Entity
@Table(name = "diet_record", indexes = {
        @Index(name = "idx_dr_user_id", columnList = "user_id"),
        @Index(name = "idx_dr_record_date", columnList = "record_date"),
        @Index(name = "idx_dr_user_date", columnList = "user_id,record_date")
})
@TableName("diet_record")
public class DietRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    /**
     * 餐次：1=早餐 2=晚餐
     */
    @Column(name = "meal_type", nullable = false)
    private Integer mealType;

    @Column(name = "content", nullable = false, length = 500)
    private String content;

    /**
     * 饮食类型：1=清淡 2=均衡 3=少油 4=油腻
     */
    @Column(name = "diet_type", nullable = false)
    private Integer dietType;

    @Column(name = "calories", nullable = false)
    private Integer calories = 0;

    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
