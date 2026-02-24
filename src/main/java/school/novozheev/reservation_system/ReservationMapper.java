package school.novozheev.reservation_system;

import org.springframework.stereotype.Component;
import school.novozheev.reservation_system.DTO.Reservation;
import school.novozheev.reservation_system.Repositories.Entities.ReservationEntity;

@Component
public class ReservationMapper {

    public Reservation toDomain(ReservationEntity reservationEntity) {
        return new Reservation(
                reservationEntity.getId(),
                reservationEntity.getUserId(),
                reservationEntity.getRoomId(),
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate(),
                reservationEntity.getStatus()
        );
    }

    public ReservationEntity toEntity(Reservation reservation) {
        return new ReservationEntity(
                reservation.id(),
                reservation.userId(),
                reservation.roomId(),
                reservation.startDate(),
                reservation.endDate(),
                reservation.status()
        );
    }
}
