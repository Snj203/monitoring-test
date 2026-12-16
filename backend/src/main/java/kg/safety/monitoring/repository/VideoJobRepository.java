package kg.safety.monitoring.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import kg.safety.monitoring.entity.VideoJob;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Access to uploaded video jobs.
 */
public interface VideoJobRepository extends JpaRepository<VideoJob, UUID> {

    /**
     * Latest jobs first.
     *
     * @param pageable page size and number
     * @return jobs ordered by upload time, newest first
     */
    List<VideoJob> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * Loads a job together with its violations in one query.
     *
     * @param id job id
     * @return the job, or empty if it does not exist
     */
    @EntityGraph(attributePaths = "violations")
    @Query("select j from VideoJob j where j.id = :id")
    Optional<VideoJob> findWithViolationsById(@Param("id") UUID id);
}
