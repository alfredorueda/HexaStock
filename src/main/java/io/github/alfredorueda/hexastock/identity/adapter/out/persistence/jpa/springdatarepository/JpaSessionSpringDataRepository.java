package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.springdatarepository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.entity.SessionJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JpaSessionSpringDataRepository extends JpaRepository<SessionJpaEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SessionJpaEntity s WHERE s.id = :id")
    Optional<SessionJpaEntity> findByIdForUpdate(@Param("id") String id);
}
