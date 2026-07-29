package victor.training.quarkus.e_rest;

import io.quarkus.cache.CacheInvalidate;
import io.quarkus.cache.CacheInvalidateAll;
import io.quarkus.cache.CacheKey;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.NoSuchElementException;

import static victor.training.quarkus.e_rest.MyException.ErrorCode.DUPLICATE_TRAINING_NAME;

/**
 * ZIUA 2: caching.
 * <pre>
 *   Spring                                    | Quarkus
 *   ------------------------------------------|---------------------------------------------------
 *   @EnableCaching                            | (nimic — extensia quarkus-cache e de ajuns)
 *   @Cacheable("trainings")                   | @CacheResult(cacheName = "trainings")
 *   @CacheEvict(cacheNames="x", allEntries=true) | @CacheInvalidateAll(cacheName = "x")
 *   @CacheEvict(cacheNames="x", key="#id")    | @CacheInvalidate(cacheName="x") + @CacheKey pe parametru
 *   @CachePut                                 | ❌ nu exista direct (foloseste CacheManager programatic)
 *   key = "#a.id + '-' + #b"  (SpEL)          | ❌ FARA SpEL: cheia = TOTI parametrii, sau doar cei @CacheKey
 *   spring.cache.type=caffeine + spec globala | quarkus.cache.caffeine."trainings".expire-after-write=10M
 *                                             |   ⭐ configurare PER CACHE, cu autocomplete
 *   Redis: spring-boot-starter-data-redis      | quarkus-cache-redis (schimbi doar dependinta)
 * </pre>
 * ⚠️ Aceleasi capcane ca ieri, neschimbate: cache pe metoda apelata din aceeasi clasa (this.x())
 * nu se activeaza; si daca uiti un {@code @CacheInvalidateAll} pe o mutatie, servesti date vechi.
 */
@ApplicationScoped
public class TrainingService {
  private static final Logger log = Logger.getLogger(TrainingService.class);

  @Inject TrainingRepo trainingRepo;

  /**
   * Spring: {@code @Cacheable("trainings")} pe metoda fara parametri ⇒ o singura intrare (SimpleKey.EMPTY).
   * Quarkus: la fel — metoda fara parametri ⇒ o singura intrare (cheia e un obiect default).
   */
  @CacheResult(cacheName = "trainings")
  public List<TrainingDto> getAllTrainings() {
    log.info("MISS: chiar interoghez baza");
    return trainingRepo.listAll().stream().map(TrainingDto::new).toList();
  }

  /** Cheia = valoarea parametrului marcat @CacheKey (aici e si singurul). */
  @CacheResult(cacheName = "trainings-by-id")
  public TrainingDto getTrainingById(@CacheKey Long id) {
    Training training = trainingRepo.findById(id);
    if (training == null) {
      throw new NoSuchElementException("Training " + id);   // ⇒ 404, vezi RestExceptionMappers
    }
    return new TrainingDto(training);
  }

  @Transactional
  @CacheInvalidateAll(cacheName = "trainings")
  public void createTraining(TrainingDto dto) {
    if (trainingRepo.getByName(dto.name) != null) {
      throw new MyException(DUPLICATE_TRAINING_NAME, dto.name);
    }
    Training entity = new Training();
    entity.name = dto.name;
    entity.description = dto.description;
    entity.startDate = dto.startDate;
    entity.teacher = new Teacher(dto.teacherId);
    trainingRepo.persist(entity);
  }

  @Transactional
  @CacheInvalidateAll(cacheName = "trainings")
  @CacheInvalidate(cacheName = "trainings-by-id")
  public void updateTraining(@CacheKey Long id, TrainingDto dto) {
    if (trainingRepo.countByNameAndIdNot(dto.name, id) != 0) {
      throw new MyException(DUPLICATE_TRAINING_NAME, dto.name);
    }
    Training training = trainingRepo.findById(id);
    if (training == null) {
      throw new NoSuchElementException("Training " + id);
    }
    // ⭐ dirty checking: nicio chemare de save()/persist(), UPDATE-ul pleaca la commit
    training.name = dto.name;
    training.description = dto.description;
    training.startDate = dto.startDate;
  }

  @Transactional
  @CacheInvalidateAll(cacheName = "trainings")
  @CacheInvalidate(cacheName = "trainings-by-id")
  public void deleteById(@CacheKey Long id) {
    trainingRepo.deleteById(id);
  }
}
