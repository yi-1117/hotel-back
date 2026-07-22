package tw.com.ispan.eeit195_01_back.room.bean;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "room_type_image")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomTypeImage {

    @Id
    @Column(name = "room_type_image")
    private String roomTypeImageId;
    // image 型別已被 SQL Server 標記為過時，改用官方建議的 varbinary(max)
    @Column(name = "room_image", columnDefinition = "varbinary(max)")
    private byte[] image;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "fk_room_type_id", nullable = false)
    private RoomType roomType;
}
