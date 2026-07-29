# Spring → Quarkus: diferențele, pe subiectele din zilele 1 și 2

Referință completă. Pentru tur ghidat cu link-uri la cod, vezi [README.md](README.md).

Legendă: ⭐ = Quarkus e mai bun/mai simplu · ⚠️ = capcană la migrare · ❌ = nu există echivalent · ✅ = verificat rulând codul din acest proiect

---

## 0. Diferența de fond: build-time vs runtime

Tot restul decurge din asta.

| | Spring Boot | Quarkus |
|---|---|---|
| Când se descoperă bean-urile | la pornire, prin **classpath scanning + reflection** | la **compilare**, prin index **Jandex** |
| Proxy-urile | generate la runtime cu **CGLIB** | generate la build cu **Gizmo** (`*_Subclass.class`, `*_ClientProxy.class`) |
| Bean lipsă / ambiguu | eroare la **startup** | eroare la **`mvn package`** |
| Bean nefolosit | rămâne în context | **șters din artefact** (dead-code elimination) |
| Pornire | 3–10 s | ~1–2 s pe JVM, ~0.02 s native |
| Preț | flexibilitate la runtime | rebuild pentru orice schimbare de structură |

⚠️ Consecința practică #1: **nu poți schimba implementarea unui bean cu un flag la pornirea jar-ului**. `@IfBuildProfile` decide la build. Dacă vrei decizie la runtime: `@LookupIfProperty` (se rezolvă la injecție prin `Instance<T>`).

---

## 1. Dependency injection & stereotipuri (ziua 1)

| Spring | Quarkus | Notă |
|---|---|---|
| `@Component` / `@Service` / `@Repository` | `@ApplicationScoped` | CDI n-are stereotipuri decorative; are **scope**, care chiar schimbă comportamentul |
| `@RestController` | `@Path` (JAX-RS) | |
| implicit **singleton** | implicit **`@Dependent`** = un obiect per punct de injecție | ⚠️ **default inversat** |
| `@Scope("prototype")` | `@Dependent` | |
| `@RequestScope` | `@RequestScoped` | nativ, fără efort |
| `@Autowired` | `@Inject` | |
| constructor injection | idem (`@Inject` opțional la un singur constructor) | ⭐ tot cea recomandată |
| `@Qualifier("beanName")` | `@Named("beanName")` sau **qualifier propriu** `@Qualifier @interface Loud` | ⭐ varianta type-safe |
| `@Primary` | `@Alternative` + `@Priority(N)` | |
| `List<Interface>` injectat | **`@All List<Interface>`** | ⚠️ fără `@All` primești eroare de build |
| `@Order(1)` = rulează **primul** | `@Priority(1)` = rulează **ultimul** | ⚠️⚠️ **ordine inversată** ✅ |
| `ApplicationContext.getBean(X)` | `Instance<X>` + `.isResolvable()` / `.get()` | |
| `@Bean` în `@Configuration` | `@Produces` (orice clasă) | nu există `@Configuration` |
| `@ComponentScan` / `@Import` | ❌ **nu există** — Jandex indexează tot modulul | ⚠️ jar-urile externe cer `jandex-maven-plugin` sau `quarkus.index-dependency.*` |
| `@Lazy` | ❌ nu există — **lenea e default-ul** | inversul se cere: `@Startup` |
| dependințe circulare interzise (Boot 2.6+) | merg din construcție (client proxies) | |
| `CommandLineRunner` / `@EventListener(ApplicationReadyEvent)` | `void onStart(@Observes StartupEvent ev)` | |
| `@PostConstruct` / `@PreDestroy` | identic (jakarta.annotation) | |
| `ApplicationEventPublisher` + `@EventListener` | `Event<T>.fire()` + `@Observes` | ⭐ în plus: `@ObservesAsync`, faze de tranzacție |
| clasă `main` + `@SpringBootApplication` | ❌ **nu e obligatorie** | `@QuarkusMain` doar dacă vrei |
| Lombok `@RequiredArgsConstructor` | merge, dar rar necesar | field injection e sigură (rezolvată la build) |

Fișiere: [`a_di/`](src/main/java/victor/training/quarkus/a_di/)

---

## 2. Configurare & profile (ziua 1 + 2)

| Spring | Quarkus | |
|---|---|---|
| `@Value("${x}")` | `@ConfigProperty(name="x")` | |
| `@Value("${x:def}")` | `@ConfigProperty(name="x", defaultValue="def")` | |
| `@Value("${x:#{null}}")` | `Optional<String>` | ⭐ mai curat |
| `Environment.getProperty()` | `Config.getValue(name, type)` | |
| `@Value("#{ SpEL }")` | ❌ **SpEL nu există nicăieri** | ⚠️ nici în cache, nici în securitate |
| `@ConfigurationProperties` pe record/clasă | **`@ConfigMapping` pe interfață** | ⭐ imutabil, generat la build |
| `@EnableConfigurationProperties` | ❌ nu trebuie | |
| `@Validated` + jakarta.validation | doar jakarta.validation | ⭐ validat automat, tot fail-fast la pornire |
| valoare default pe câmp | `@WithDefault("...")` | |
| `@PostConstruct` pe clasa de props | ❌ (e interfață) — folosește un observer de `StartupEvent` | |
| `application.yml` nativ | `application.properties` nativ; **YAML = extensie** `quarkus-config-yaml` | |
| `application-fr.yml` (fișier separat) | `%fr.prop=...` (prefix, **același fișier**) | ⭐ vezi dintr-o privire ce diferă |
| `-Dspring.profiles.active=fr` | `-Dquarkus.profile=fr` | |
| profile arbitrare | `dev` / `test` / `prod` sunt **implicite** (`quarkus:dev` ⇒ dev, `@QuarkusTest` ⇒ test) | |
| ordinea surselor (listă fixă) | **ordinal numeric** (SmallRye Config) | sysprops 400 · env 300 · `.env` 295 ⭐ · `config/application.properties` 260 · classpath 250 |
| `@ConditionalOnProperty` | `@IfBuildProperty` (build) / `@LookupIfProperty` (runtime) | |
| `@ConditionalOnMissingBean` | `@DefaultBean` | |
| `@ConditionalOnClass` | ❌ — o rezolvă extensia, la build | |
| `@Profile("x")` / `@Profile("!x")` | `@IfBuildProfile("x")` / `@UnlessBuildProfile("x")` | |
| auto-configuration | **extensii** cu build steps | mai puternic, dar scrii extensia, nu doar un `@Configuration` |

Fișiere: [`b_config/Props.java`](src/main/java/victor/training/quarkus/b_config/Props.java), [`b_config/ConfigDemo.java`](src/main/java/victor/training/quarkus/b_config/ConfigDemo.java), [`application.properties`](src/main/resources/application.properties)

---

## 3. Proxy-uri și AOP (ziua 1)

| Spring | Quarkus | |
|---|---|---|
| `@Aspect` + `@Around` | `@InterceptorBinding` + `@Interceptor` + `@AroundInvoke` | |
| `ProceedingJoinPoint` | `InvocationContext` | |
| **pointcut expressions** (`execution(...)`, `within(...)`) | ❌ **nu există** — trebuie să **adnotezi** metoda/clasa | ⚠️ dar și protecție: `execution(* *(..))` nu se poate scrie |
| `@Order` pe aspect | `@Priority` | |
| `@Before` / `@After` / `@AfterThrowing` | doar `@AroundInvoke` (+ `@AroundConstruct`) | faci try/finally |
| self-invocation `this.m()` **sare peste proxy** | ✅ **NU sare — interceptorul RULEAZĂ** | ⚠️⚠️ vezi mai jos |
| `@Transactional` pe metodă privată = **tăcere** | ✅ **build failure**: `"@Logged will have no effect ... because the method is private"` | ⭐ |
| clasă/metodă `final` rupe proxy-ul | idem, dar `quarkus.arc.transform-unproxyable-classes` (on by default) șterge `final` la build | ⭐ |
| obiect creat cu `new` | idem — fără interceptori | |

### ⚠️⚠️ Cea mai surprinzătoare diferență: self-invocation funcționează

- **Spring**: proxy-ul CGLIB e un obiect **separat** care delegă către o instanță curată. Înăuntru, `this` = instanța goală ⇒ `this.metoda()` sare peste `@Transactional`/`@Cacheable`/aspect.
- **Quarkus**: instanța bean-ului **ESTE** `Maths_Subclass`, care suprascrie metoda interceptată. `this.sum()` face dispatch virtual ⇒ **interceptorul rulează**.

✅ Verificat: `GET /maths/trap` produce linia `→ Maths.sum` în log.

⇒ Capcana #1 din Spring nu există în Quarkus. **Dar atenție la drumul invers**: cod care merge în Quarkus se rupe TĂCUT când îl portezi în Spring.

Ce rămâne rupt și aici: metode `private` / `static` / `final`, obiecte create cu `new`. ✅ `GET /maths/trap-private`

Fișiere: [`c_proxy/`](src/main/java/victor/training/quarkus/c_proxy/)

---

## 4. REST (ziua 2)

| Spring MVC | Jakarta REST (Quarkus) | |
|---|---|---|
| `@RequestMapping("/x")` | `@Path("/x")` | |
| `@GetMapping("/y")` | `@GET @Path("/y")` | |
| `@PathVariable Long id` | `@PathParam("id") Long id` | ⚠️ numele e **obligatoriu** |
| `@RequestParam` / `@RequestHeader` | `@QueryParam` / `@HeaderParam` | |
| `@RequestBody Dto dto` | `Dto dto` (parametrul neadnotat = body) | ⭐ mai puțin zgomot |
| record de criterii bindat automat | `@BeanParam` + `@QueryParam` pe câmpuri | |
| `ResponseEntity<T>` | `Response` sau **`RestResponse<T>`** | ⭐ type-safe |
| `@ResponseStatus(CREATED)` | `@ResponseStatus(201)` (org.jboss.resteasy.reactive) | |
| `@Valid` / `@Validated` | `@Valid` (identic) | |
| `@Validated(Grup.class)` — **grupuri de validare** | ❌ nu pe endpoint — `validator.validate(dto, Grup.class)` programatic | ⚠️ |
| `@RestControllerAdvice` + `@ExceptionHandler` | `@ServerExceptionMapper` pe metode ⭐ sau `@Provider ExceptionMapper<T>` | |
| `MessageSource` + `messages.properties` | ❌ — `ResourceBundle` sau `@MessageBundle` (Qute, type-safe) | |
| springdoc-openapi | `quarkus-smallrye-openapi` (+ Swagger UI automat în dev) | ⭐ |

⚠️ Capcană verificată: un `@ServerExceptionMapper` pe `Exception` înghite și `NotFoundException` a frameworkului ⇒ **orice URL greșit devine 500**. Lasă `WebApplicationException` să treacă. (Identic cu `@ExceptionHandler(Exception.class)` în Spring.)

Fișiere: [`e_rest/`](src/main/java/victor/training/quarkus/e_rest/)

---

## 5. Tranzacții și JPA (ziua 2)

### Ce e **identic** (e același Hibernate + același model de thread)
- tranzacția e legată de **thread**; sari pe alt thread și ai ieșit din ea
- **RuntimeException ⇒ rollback, checked exception ⇒ COMMIT** (aceeași moștenire EJB)
- excepție prinsă în aceeași metodă ⇒ proxy-ul n-o vede ⇒ commit
- rollback-only e ireversibil ✅ (verificat: `/tx/play` lasă 1 rând în DB, nu 4)
- **flush ≠ commit**, write-behind, **dirty checking** fără `save()`, first-level cache

### Ce diferă

| Spring | Quarkus (JTA / Narayana) | |
|---|---|---|
| `org.springframework...Transactional` | `jakarta.transaction.Transactional` | |
| `propagation = Propagation.X` | `@Transactional(TxType.X)` | |
| `rollbackFor` / `noRollbackFor` | `rollbackOn` / `dontRollbackOn` | |
| `Propagation.NESTED` | ❌ nu există (JTA n-are savepoints) | |
| **`readOnly = true`** | ❌ **nu există** — `em.unwrap(Session.class).setDefaultReadOnly(true)` | ⚠️ |
| `isolation = ...` pe adnotare | ❌ — se setează pe datasource | |
| `timeout = 30` | `@TransactionConfiguration(timeout=30)` sau `QuarkusTransaction` | |
| `TransactionTemplate` | **`QuarkusTransaction.requiringNew().run(...)`** | ⭐ fluent |
| `TransactionSynchronizationManager.isActualTransactionActive()` | `QuarkusTransaction.isActive()` | |
| `@TransactionalEventListener(AFTER_COMMIT)` | `@Observes(during = TransactionPhase.AFTER_SUCCESS)` | ⭐ CDI standard |
| `@Transactional` local (`this.m()`) nu deschide tx | ✅ **deschide** (vezi §3) | ⚠️ |
| commit pe tx rollback-only ⇒ `UnexpectedRollbackException` ⇒ **500** | ✅ **rollback tăcut, HTTP 200** | ⚠️⚠️ mai periculos: userul primește OK pentru o operație care n-a salvat nimic |
| **HikariCP**, `maximum-pool-size` default **10** | **Agroal**, `quarkus.datasource.jdbc.max-size` default **20** | |
| **p6spy** + `spy.properties` | ❌ nu-ți trebuie: `quarkus.hibernate-orm.log.sql` + `.log.bind-parameters` | ⭐ |
| Spring Data `JpaRepository` | **Panache**: `PanacheRepository<T>` (clasă) sau `PanacheEntity` (active record) | |
| `repo.save(e)` | `e.persist()` / `repo.persist(e)` | |
| `findById(id)` → `Optional` | → entitatea sau **null** (`findByIdOptional` pt Optional) | ⚠️ |
| **derived query methods** (`findByNameAndAge...`) | ❌ nu există — `find("name = ?1 and age > ?2", ...)` | |
| `@Query` / `@Modifying` | `find(...)` / `update(...)` | |
| `@Lock(PESSIMISTIC_WRITE)` | `.withLock(LockModeType.PESSIMISTIC_WRITE)` | |
| open-session-in-view = **true** by default | ✅ sesiunea e **request-scoped** ⇒ practic același efect | ⭐ mai puțin surprinzător decât se așteaptă lumea |

✅ Verificat: `GET /jpa/lazy-fara-tx?tags=true` **merge** (200). Granița reală nu e tranzacția, ci **contextul de request** — vezi §6.

⚠️ Fără tranzacție, **scrierile** tot nu merg: `persist()` ⇒ `TransactionRequiredException`.

Fișiere: [`f_tx/`](src/main/java/victor/training/quarkus/f_tx/)

---

## 6. Multi-threading (ziua 2)

| Spring | Quarkus | |
|---|---|---|
| **`@Async`** + `@EnableAsync` | ❌ **nu există** | |
| `ThreadPoolTaskExecutor` ca `@Bean` | **`@Inject ManagedExecutor`** | ⭐ nu-l definești |
| `@ConfigurationProperties("pool.bar")` | `quarkus.thread-pool.*` | |
| `setTaskDecorator(ContextSnapshot...)` ca să nu pierzi trace id | ✅ **propagare automată** | ⭐⭐ nu ai ce să uiți |
| `CompletableFuture.supplyAsync(f)` fără executor ⇒ `ForkJoinPool.commonPool` | **identic** — aceeași greșeală, același preț | ⚠️ regula rămâne: **niciodată `*Async(...)` fără executor** |
| `.get()` blochează thread-ul de Tomcat | idem (worker thread) | |
| fire-and-forget: `@Async void notify()` | `EventBus.send()` + `@ConsumeEvent(blocking=true)` | ⭐ decuplat, testabil |
| — | **`@RunOnVirtualThread`** | ⭐ nu are echivalent în adnotările Spring |
| WebFlux / `Mono`/`Flux` | **Mutiny** `Uni`/`Multi` | |
| Resilience4j `@Retry`, `@CircuitBreaker` | MicroProfile Fault Tolerance `@Retry`, `@Timeout`, `@Fallback`, `@CircuitBreaker`, `@Asynchronous` | |

✅ Demo decisiv: `GET /jpa/lazy-alt-thread?managed=true` → **OK** · `?managed=false` → **💥 ContextNotActiveException**

Fișiere: [`g_async/`](src/main/java/victor/training/quarkus/g_async/)

---

## 7. Cache (ziua 2)

| Spring | Quarkus | |
|---|---|---|
| `@EnableCaching` | ❌ nu trebuie (extensia e de ajuns) | |
| `@Cacheable("x")` | `@CacheResult(cacheName="x")` | |
| `@CacheEvict(allEntries=true)` | `@CacheInvalidateAll(cacheName="x")` | |
| `@CacheEvict(key="#id")` | `@CacheInvalidate` + `@CacheKey` pe parametru | |
| `@CachePut` | ❌ — programatic, prin `Cache` injectat | |
| `key = "#a.id"` (SpEL) | ❌ — cheia = toți parametrii, sau doar cei `@CacheKey` | |
| `spring.cache.caffeine.spec=...` (global) | `quarkus.cache.caffeine."x".expire-after-write=10M` (**per cache**) | ⭐ cu autocomplete |
| `spring-boot-starter-data-redis` | `quarkus-cache-redis` (schimbi doar dependința) | |

⚠️ Capcanele rămân: cache pe metodă apelată cu `this.` — **aici merge** (vezi §3); dacă uiți un evict pe o mutație, servești date vechi.

Fișier: [`e_rest/TrainingService.java`](src/main/java/victor/training/quarkus/e_rest/TrainingService.java)

---

## 8. Ops (ziua 2)

| Spring Actuator | Quarkus | |
|---|---|---|
| `/actuator/health` | `/q/health` | ⚠️ prefixul se schimbă în probe-urile k8s |
| `/actuator/health/liveness` \| `/readiness` | `/q/health/live` \| `/q/health/ready` | |
| — | `/q/health/started` (`@Startup`) | |
| `/actuator/prometheus` | `/q/metrics` | |
| `implements HealthIndicator` | `implements HealthCheck` + `@Liveness`/`@Readiness` | |
| `management.endpoints.web.exposure.include=*` | ❌ nu trebuie | |
| `management.server.port=9090` | `quarkus.management.enabled=true` + `quarkus.management.port` | ⭐ tot `/q` pe alt port |
| `/actuator/beans`, `/env`, `/mappings` | **Dev UI** `/q/dev` (doar în dev, mult mai bogat) | ⭐ |
| Micrometer `@Timed`, `@Counted` | ✅ **exact aceleași adnotări** | |

Fișier: [`h_ops/TeacherBioHealthCheck.java`](src/main/java/victor/training/quarkus/h_ops/TeacherBioHealthCheck.java)

---

## 9. HTTP client

| Spring | Quarkus |
|---|---|
| `RestTemplate` | ❌ |
| `RestClient` (blocant) | `QuarkusRestClientBuilder` (programatic) |
| `WebClient` (reactiv) | aceeași interfață, cu `Uni<T>` |
| `@FeignClient` (Spring Cloud, opțional) | **`@RegisterRestClient`** ⭐ = modul standard |
| `spring.cloud.openfeign.client.config.x.url` | `quarkus.rest-client.x.url` |

Fișier: [`g_async/DrinksApiClient.java`](src/main/java/victor/training/quarkus/g_async/DrinksApiClient.java)

---

## 10. Testare (ziua 3)

| Spring | Quarkus |
|---|---|
| `@SpringBootTest` | `@QuarkusTest` |
| `MockMvc` / `TestRestTemplate` | **RestAssured** (inclus) |
| `@MockBean` / `@SpyBean` | `@InjectMock` / `@InjectSpy` |
| `@TestPropertySource` | `@TestProfile` (clasă, nu string-uri) |
| `@Testcontainers` + `@Container` manual | ⭐⭐ **Dev Services**: containerul pornește singur, și în `quarkus:dev`, și în teste |
| `@DataJpaTest` și alte slice tests | ❌ nu există — contextul pornește oricum în ~1s |
| context caching între teste | idem; alt `@TestProfile` ⇒ restart |
| `@Primary` pe subclasă în `src/test` | `@Alternative @Priority(1)` sau `io.quarkus.test.Mock` |

Fișiere: [`src/test/java/`](src/test/java/victor/training/quarkus/)

---

## 11. Punți de migrare (dacă porți cod existent)

Quarkus are extensii de compatibilitate care înțeleg adnotările Spring:

| Extensie | Ce acceptă |
|---|---|
| `quarkus-spring-di` | `@Autowired`, `@Component`, `@Service`, `@Qualifier`, `@Value` |
| `quarkus-spring-web` | `@RestController`, `@GetMapping`, `@PathVariable`, `@RequestBody` |
| `quarkus-spring-data-jpa` | `JpaRepository` + **derived query methods** |
| `quarkus-spring-security`, `-cache`, `-scheduled` | echivalentele lor |

⚠️ Sunt **punți**, nu destinație: acoperă un subset, nu primesc feature-uri noi, și te țin într-un model mental care nu se potrivește cu build-time. Bune ca să migrezi în pași; prost ca stare finală.

---

## Rezumat: ce te lovește efectiv la migrare

1. ⚠️ **`@Priority` e invers față de `@Order`** — lanțul rulează exact pe dos, tăcut
2. ⚠️ **`@Dependent` e default-ul CDI**, nu singleton
3. ⚠️ **`@All` obligatoriu** pentru `List<Interface>`
4. ⚠️ **Nu există SpEL** — orice `#{...}` sau `key="#a.id"` trebuie rescris
5. ⚠️ **Nu există pointcut-uri** — fiecare metodă interceptată trebuie adnotată
6. ⚠️ **`readOnly=true` nu există**
7. ⚠️ **Rollback tăcut** pe tx rollback-only (Spring aruncă `UnexpectedRollbackException`)
8. ⚠️ **`@PathParam("id")` cere numele explicit**
9. ⚠️ **Grupurile de validare** nu merg declarativ pe endpoint
10. ⚠️ **Profilurile se decid la BUILD** — nu mai comuți implementarea dintr-un flag la pornire
11. ⭐ **Self-invocation merge** — bine în Quarkus, capcană când portezi înapoi în Spring
12. ⭐ **Context propagation gratuit**, **Dev Services**, **Dev UI**, **fail la build** în loc de tăcere în prod
