package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.springdatarepository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.jpa.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface JpaUserSpringDataRepository extends JpaRepository<UserJpaEntity, String> {

    Optional<UserJpaEntity> findByEmail(String email);
}
