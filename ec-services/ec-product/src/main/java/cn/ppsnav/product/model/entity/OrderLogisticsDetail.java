package cn.ppsnav.product.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 物流轨迹详情实体类（记录物流的每个节点）
 */
@Data
@Accessors(chain = true)
@Entity
@Table(name = "order_logistics_detail", indexes = {
        @Index(name = "idx_logistics_id", columnList = "logistics_id")
})
@TableName("order_logistics_detail")
public class OrderLogisticsDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /**
     * 物流ID
     */
    @Column(name = "logistics_id", nullable = false)
    private Long logisticsId;

    /**
     * 时间点
     */
    @Column(name = "time", nullable = false)
    private LocalDateTime time;

    /**
     * 地点
     */
    @Column(name = "location", nullable = false, length = 200)
    private String location;

    /**
     * 描述
     */
    @Column(name = "description", nullable = false, length = 500)
    private String description;

    /**
     * 创建时间
     */
    @CreationTimestamp
    @TableField(fill = FieldFill.INSERT)
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
