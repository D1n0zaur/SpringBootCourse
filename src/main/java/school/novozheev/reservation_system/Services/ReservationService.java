package school.novozheev.reservation_system.Services;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.stereotype.Service;
import school.novozheev.reservation_system.DTO.Reservation;
import school.novozheev.reservation_system.DTO.ReservationStatus;
import school.novozheev.reservation_system.Repositories.Entities.ReservationEntity;
import school.novozheev.reservation_system.Repositories.ReservationRepository;
import school.novozheev.reservation_system.ReservationMapper;

import java.time.LocalDate;
import java.util.*;

import static school.novozheev.reservation_system.DTO.ReservationStatus.*;

@Service
public class ReservationService {
    private final ReservationRepository repository;
    private final static Logger log = LoggerFactory.getLogger(ReservationService.class);
    private final ReservationMapper mapper;

    public ReservationService(ReservationRepository repository, ReservationMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<Reservation> getAllReservations() {
        List<ReservationEntity> allEntities =  repository.findAll();

        return allEntities.stream()
                    .map(mapper::toDomain).toList();
    }

    public Reservation getReservationById(Long id) {
        ReservationEntity reservationEntity = repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Reservation with id="+id+" not found"));

        return mapper.toDomain(reservationEntity);
    }

    public Reservation createReservation(Reservation reservationToCreate) {
        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }
        if (reservationToCreate.startDate().isAfter(reservationToCreate.endDate())) {
            throw new IllegalArgumentException("End date should be after start date");
        }

        var entityToSave = mapper.toEntity(reservationToCreate);
        entityToSave.setStatus(ReservationStatus.PENDING);

        var savedEntity = repository.save(entityToSave);

        return mapper.toDomain(savedEntity);
    }

    public Reservation updateReservation(
            Long id,
            Reservation reservationToUpdate
    ) {
        var reservationEntity = repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Reservation with id="+id+" not found"));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Can not modify reservation: status="+reservationEntity.getStatus());
        }
        if (reservationToUpdate.startDate().isAfter(reservationToUpdate.endDate())) {
            throw new IllegalArgumentException("End date should be after start date");
        }

        var reservationToSave = mapper.toEntity(reservationToUpdate);
        reservationToSave.setId(reservationEntity.getId());
        reservationToSave.setStatus(ReservationStatus.PENDING);

        var updatedReservation = repository.save(reservationToSave);

        return mapper.toDomain(updatedReservation);
    }

    @Transactional
    public void cancelReservation(Long id) {
        var reservation  = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Reservation with id="+id+" not found"));

        if (!reservation.getStatus().equals(ReservationStatus.PENDING)) {
            throw new IllegalStateException("Reservation status must be PENDING");
        }

        repository.setStatus(id, ReservationStatus.CANCELLED);
        log.info("Successfully cancelled reservation: id={}", id);
    }

    public Reservation approveReservation(Long id) {
        var reservationEntity = repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Reservation with id="+id+" not found"));

        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Can not approve reservation: status="+reservationEntity.getStatus());
        }

        var isConflict = isReservationConflict(
                reservationEntity.getRoomId(),
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate()
        );
        if (isConflict) {
            throw new IllegalStateException("Can not approve reservation because of conflict");
        }

        reservationEntity.setStatus(APPROVED);
        repository.save(reservationEntity);

        return mapper.toDomain(reservationEntity);
    }

    private boolean isReservationConflict(
            Long roomId,
            LocalDate startDate,
            LocalDate endDate
    ) {
        List<Long> conflictingIds = repository.findConflictReservationIds(roomId, startDate, endDate, ReservationStatus.APPROVED);

        if (conflictingIds.isEmpty()) {
            return false;
        }

        log.info("Conflict with ids={}", conflictingIds);
        return true;
    }
}
