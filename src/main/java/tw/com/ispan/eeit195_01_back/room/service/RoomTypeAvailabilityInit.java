package tw.com.ispan.eeit195_01_back.room.service;

import java.time.LocalDate;

import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;

@Service
@Transactional
public class RoomTypeAvailabilityInit {
    private final RoomTypeAvailabilityService roomTypeAvailabilityService;

    public RoomTypeAvailabilityInit(RoomTypeAvailabilityService roomTypeAvailabilityService) {
        this.roomTypeAvailabilityService = roomTypeAvailabilityService;
    }

    @PostConstruct
    public void init() {
        int year = LocalDate.now().getYear();
        roomTypeAvailabilityService.initializeMSSQL(
            LocalDate.of(year, 1, 1),
            LocalDate.of(year + 1, 12, 31) // 涵蓋今年和明年
        );
        roomTypeAvailabilityService.initializeRedis();
    }
}
