# Quarkus pentru devi de Spring

Ziua 3, Spring+Quarkus @ DB. Aceleași exerciții ca în zilele 1–2 ([victorrentea/spring](https://github.com/victorrentea/spring), branch `db26jul`), rescrise în Quarkus — **doar ca să se vadă unde diferă**.

Fiecare fișier are în Javadoc tabelul Spring ↔ Quarkus pentru subiectul lui. Referința completă: **[DIFFERENCES.md](DIFFERENCES.md)**.

```bash
./mvnw quarkus:dev     # live reload, Dev UI pe http://localhost:8085/q/dev
./mvnw test            # 12 teste
```
Portul e **8085**, ca să poți ține `spring-app` pornit pe 8080 și să compari.

---

## Ideea de bază: totul se mută la build

Spring descoperă bean-urile **la pornire**, prin scanare + reflection, și generează proxy-uri CGLIB **la runtime**.
Quarkus face totul **la `mvn package`**: indexează cu Jandex, generează proxy-urile ca fișiere `.class`, și **șterge din artefact bean-urile nefolosite**.

```bash
unzip -l target/quarkus-app/quarkus/generated-bytecode.jar | grep Maths
#  → Maths_Bean.class, Maths_ClientProxy.class, Maths_Subclass.class
```
⭐ Decompilează-le în IntelliJ: e exact demo-ul "decorator scris de mână" din ziua 1, doar că îl poți **citi**.

Consecințe: pornire în ~2s, merge pe GraalVM native — dar **un bean lipsă sau ambiguu oprește build-ul**, nu startup-ul, și nu mai poți schimba implementarea cu un flag la pornirea jar-ului.

---

## Turul, pe subiectele din zilele 1–2

### [`a_di/`](src/main/java/victor/training/quarkus/a_di/) — injecție, stereotipuri, scope-uri
Nu există `@Service`/`@Repository`/`@RestController` — doar **scope**, și el chiar contează:
`@ApplicationScoped` (singleton leneș, cu client proxy) vs `@Singleton` (fără proxy) vs `@Dependent`.

⚠️ **Default-ul CDI e `@Dependent`** = un obiect nou per punct de injecție. Exact inversul Spring-ului. → [`Scopes.java`](src/main/java/victor/training/quarkus/a_di/Scopes.java)

⚠️ `@Lazy` nu există **pentru că lenea e default-ul**. Inversul se cere explicit (`@Startup`). → [`Sloth.java`](src/main/java/victor/training/quarkus/a_di/Sloth.java)

Ambiguitatea de beanuri crapă **la build**, nu la startup. Rezolvarea preferată rămâne cea de ziua 1 — lasă **mediul** să aleagă implementarea, nu `@Qualifier` hardcodat. → [`MailServiceImpl`](src/main/java/victor/training/quarkus/a_di/MailServiceImpl.java) / [`MailServiceDummy`](src/main/java/victor/training/quarkus/a_di/MailServiceDummy.java) / qualifier type-safe în [`Loud.java`](src/main/java/victor/training/quarkus/a_di/Loud.java)

`@Bean` ⇒ `@Produces`; `@ConditionalOnMissingBean` ⇒ `@DefaultBean`. **`@ComponentScan` și `@Import` nu există** — Jandex indexează tot modulul, deci "am pus configul în alt pachet și nu s-a încărcat" nu se poate întâmpla. (⚠️ Dar jar-urile externe cer index explicit.) → [`Beans.java`](src/main/java/victor/training/quarkus/a_di/Beans.java)

### [`b_config/`](src/main/java/victor/training/quarkus/b_config/) — config și profile
`@ConfigurationProperties` pe record ⇒ **`@ConfigMapping` pe interfață**, generată la build, imutabilă, validată automat cu aceleași adnotări jakarta. Tot fail-fast la pornire. → [`Props.java`](src/main/java/victor/training/quarkus/b_config/Props.java)

Profilurile nu mai sunt fișiere separate, ci un **prefix pe linie**: `%dev.`, `%fr.` în [`application.properties`](src/main/resources/application.properties). `dev`/`test`/`prod` sunt implicite.

⚠️ **SpEL nu există**, nicăieri: nici `@Value("#{...}")`, nici `@Cacheable(key="#a.id")`, nici `@PreAuthorize("... #id ...")`. → [`ConfigDemo.java`](src/main/java/victor/training/quarkus/b_config/ConfigDemo.java)

### [`c_proxy/`](src/main/java/victor/training/quarkus/c_proxy/) — AOP și cele două surprize
`@Aspect`+`@Around` ⇒ `@InterceptorBinding` + `@Interceptor` + `@AroundInvoke`.
⚠️ **Nu există pointcut expressions.** Singurul mod de a lega un interceptor e să pui adnotarea. Recomandarea lui Victor (adnotare proprie, nu `execution(* *(..))`) e aici singura variantă. → [`Logged.java`](src/main/java/victor/training/quarkus/c_proxy/Logged.java), [`LoggedInterceptor.java`](src/main/java/victor/training/quarkus/c_proxy/LoggedInterceptor.java)

⭐⭐ **Self-invocation FUNCȚIONEAZĂ.** În Spring, proxy-ul e un obiect separat care delegă către o instanță curată ⇒ `this.metoda()` sare peste tot. În Quarkus, instanța bean-ului **este** `Maths_Subclass`, deci apelul local face dispatch virtual și **interceptorul rulează**.

```
GET /maths/trap            → în log apare "→ Maths.sum"   (în Spring NU ar apărea)
GET /maths/trap-private    → nu apare  (private rămâne rupt și aici)
```
⚠️ Deci capcana #1 din Spring nu există aici — dar cod care merge în Quarkus se rupe **tăcut** când îl portezi înapoi. → [`Maths.java`](src/main/java/victor/training/quarkus/c_proxy/Maths.java)

⭐ Și: dacă pui o adnotare de interceptor pe o metodă privată, **Quarkus refuză să facă build**. Spring compilează, pornește și tace.

### [`d_chain/`](src/main/java/victor/training/quarkus/d_chain/) — exercițiul EMAG
`List<OfferProcessor>` injectat ⇒ **`@All List<OfferProcessor>`** (fără `@All`, eroare de build).

⚠️⚠️ **Ordinea e inversată**: `@Order(1)` rulează primul în Spring, `@Priority(1)` rulează **ultimul** în Quarkus. Copiezi mecanic 1..4 și lanțul rulează pe dos — transportul gratuit se calculează înaintea reducerilor. De asta aici e 40/30/20/10. → [`OfferGateway.java`](src/main/java/victor/training/quarkus/d_chain/OfferGateway.java), prins de [`OfferGatewayTest`](src/test/java/victor/training/quarkus/d_chain/OfferGatewayTest.java)

Lecția de ieri, neschimbată: **dacă ordinea contează, fixeaz-o explicit și testeaz-o.**

### [`e_rest/`](src/main/java/victor/training/quarkus/e_rest/) — REST, erori, cache
`@RestControllerAdvice` ⇒ **`@ServerExceptionMapper`** (metode, semnătură liberă). Regula rămâne: nu prinde excepții în resource ca să întorci 404 — "este crimă". → [`RestExceptionMappers.java`](src/main/java/victor/training/quarkus/e_rest/RestExceptionMappers.java)

⚠️ Capcană verificată: un mapper pe `Exception` înghite și `NotFoundException` a frameworkului ⇒ **orice URL greșit devine 500** (inclusiv `/q/health`). Lasă `WebApplicationException` să treacă.

Cache: `@Cacheable`/`@CacheEvict` ⇒ `@CacheResult`/`@CacheInvalidateAll`, configurat **per cache** în properties. → [`TrainingService.java`](src/main/java/victor/training/quarkus/e_rest/TrainingService.java)

Spring Data ⇒ **Panache**, în ambele stiluri: repository ([`TrainingRepo`](src/main/java/victor/training/quarkus/e_rest/TrainingRepo.java)) și active record ([`MyEntity`](src/main/java/victor/training/quarkus/f_tx/MyEntity.java)). ⚠️ Fără derived query methods; scrii `find("name = ?1", x)`.

### [`f_tx/`](src/main/java/victor/training/quarkus/f_tx/) — tranzacții
**Identic**: un thread + o conexiune + un commit · RuntimeException ⇒ rollback, **checked ⇒ COMMIT** · rollback-only ireversibil · flush ≠ commit · dirty checking fără `save()`.

**Diferit**: `jakarta.transaction.Transactional` · `rollbackOn` în loc de `rollbackFor` · ❌ **`readOnly=true` nu există** · ❌ `NESTED` nu există · `TransactionTemplate` ⇒ ⭐ `QuarkusTransaction.requiringNew().run(...)` · `@TransactionalEventListener` ⇒ `@Observes(during=AFTER_SUCCESS)` · Hikari(10) ⇒ **Agroal(20)** · **p6spy nu mai e nevoie** (`quarkus.hibernate-orm.log.sql` + `.log.bind-parameters`).

⚠️⚠️ **Rollback tăcut**: `/tx/play` lasă 1 rând în DB (nu 4) și totuși întoarce **HTTP 200**. În Spring, commit-ul unei tranzacții rollback-only aruncă `UnexpectedRollbackException` ⇒ 500. Aici userul primește "OK" pentru o operație care n-a salvat nimic. Verifică cu `/tx/count`. → [`PlayTransactions.java`](src/main/java/victor/training/quarkus/f_tx/PlayTransactions.java)

⭐ Lazy loading: **merge și fără tranzacție** — sesiunea e legată de contextul de *request*, deci ai de facto echivalentul lui open-session-in-view. Scrierile însă cer tranzacție. → [`PlayJpa.java`](src/main/java/victor/training/quarkus/f_tx/PlayJpa.java)

Propagarea: aceleași scenarii ca ieri (audit peste rollback, import pe linii, `NOT_SUPPORTED` la pași lenți). Sfatul rămâne: **secvențial, nu imbricat**. → [`Propagation.java`](src/main/java/victor/training/quarkus/f_tx/Propagation.java)

### [`g_async/`](src/main/java/victor/training/quarkus/g_async/) — "cea mai periculoasă adnotare"
⚠️ **`@Async` nu există.** În loc: `ManagedExecutor` injectat (nu-l definești, nu-l configurezi cu cod), `EventBus` + `@ConsumeEvent` pentru fire-and-forget, `@RunOnVirtualThread`, Mutiny.

⭐⭐ **Context propagation e ON by default.** În Spring a trebuit `setTaskDecorator(...)` cu `ContextSnapshot`, neapărat înainte de `initialize()`, ca să nu pierzi trace id-ul. Aici n-ai ce să uiți:

```
GET /jpa/lazy-alt-thread?managed=true   → OK, tags=[tag1, tag2]
GET /jpa/lazy-alt-thread?managed=false  → 💥 ContextNotActiveException
```
`managed=false` = `CompletableFuture.supplyAsync` fără executor = `ForkJoinPool.commonPool`. **Regula de ieri rămâne literalmente aceeași: niciodată un `*Async(...)` fără executor.**

Ce nu se schimbă: excepția din thread-ul secundar tot dispare · `.get()` tot blochează thread-ul de request · pool saturat ⇒ liveness probe mort ⇒ k8s restartează podul.
→ [`BarResource.java`](src/main/java/victor/training/quarkus/g_async/BarResource.java), [`DrinksClient.java`](src/main/java/victor/training/quarkus/g_async/DrinksClient.java)

`RestTemplate`/Feign ⇒ **`@RegisterRestClient`** — în Quarkus clientul declarativ nu e o opțiune, e modul standard. → [`DrinksApiClient.java`](src/main/java/victor/training/quarkus/g_async/DrinksApiClient.java)

### [`h_ops/`](src/main/java/victor/training/quarkus/h_ops/) — Actuator
`/actuator/*` ⇒ **`/q/*`** (⚠️ schimbă probe-urile din k8s). `HealthIndicator` ⇒ `HealthCheck` + `@Liveness`/`@Readiness`. Micrometer `@Timed` — ⭐ **exact aceeași adnotare**. Nimic de expus manual, și poți muta tot `/q` pe alt port. → [`TeacherBioHealthCheck.java`](src/main/java/victor/training/quarkus/h_ops/TeacherBioHealthCheck.java)

### [`i_panache/`](src/main/java/victor/training/quarkus/i_panache/) — mini-exemplu de persistență cu Panache
CRUD complet pe o entitate, în stil **Active Record**, de la entitate până la test. E varianta scurtă a lui `e_rest` + `f_tx`, într-un singur pachet, dacă vrei să vezi tot lanțul dintr-o bucată.

`User extends PanacheEntity` (îți dă `id`-ul gratis; `PanacheEntityBase` doar când vrei id-ul tău), câmpuri **publice**, iar query-ul e o **metodă statică pe clasa entitate** — fără repository injectat: → [`User.java`](src/main/java/victor/training/quarkus/i_panache/User.java)

```java
@ApplicationScoped
public class UserService {
  public List<User> getGmailUsers() {
    // You call the static methods directly on the Entity class
    return User.findByEmailDomain("@gmail.com");
  }
}
```
⚠️ **Fără repository ≠ fără tranzacții**: citirile merg fără `@Transactional`, dar orice `persist()`/`delete()` fără tranzacție aruncă `TransactionRequiredException`. → [`UserService.java`](src/main/java/victor/training/quarkus/i_panache/UserService.java)

⚠️ `findByEmailEndingWith(...)` **nu se generează din nume** — scrii `find("email like ?1", Sort.by("name"), ...)`. Și `findById` întoarce **null**, nu `Optional`.

⚠️ `USER` e cuvânt rezervat în H2 (și în Postgres) ⇒ `@Table(name = "app_user")`. Clasa rămâne `User`, HQL-ul scrie tot `User`.

⭐ La test: `@DataJpaTest` nu există (nu-ți trebuie slices când contextul pornește în ~1s), iar adnotarea care face **rollback** la finalul testului e **`@TestTransaction`** — ⚠️ `@Transactional` pe un test în Quarkus **comite**. → [`UserServiceTest`](src/test/java/victor/training/quarkus/i_panache/UserServiceTest.java), [`UserResourceTest`](src/test/java/victor/training/quarkus/i_panache/UserResourceTest.java)

---

## Endpoint-uri de jucat

```bash
curl localhost:8085/maths/trap                       # self-invocation: interceptorul RULEAZĂ
curl localhost:8085/maths/trap-private               # private: nu rulează
curl localhost:8085/tx/count                         # înainte
curl localhost:8085/tx/play                          # 200... dar ce s-a salvat?
curl localhost:8085/tx/count                         # după
curl "localhost:8085/jpa/lazy-alt-thread?managed=true"
curl "localhost:8085/jpa/lazy-alt-thread?managed=false"
curl localhost:8085/jpa/write-behind                 # unde apare INSERT-ul în log?
time curl localhost:8085/api/drink                   # 1s+1s ⇒ 1s
curl localhost:8085/api/trainings                    # de 2 ori: MISS apoi HIT
curl localhost:8085/api/users/gmail                  # User.findByEmailDomain("@gmail.com")
curl -X POST localhost:8085/api/users -H 'Content-Type: application/json' \
     -d '{"name":"Dan","email":"dan@gmail.com"}'     # persist() ⇒ id populat în răspuns
curl localhost:8085/q/health && curl localhost:8085/q/metrics
```

---

## Top 12 lucruri care te lovesc la migrare

1. ⚠️ `@Priority` e **invers** față de `@Order`
2. ⚠️ default-ul CDI e `@Dependent`, nu singleton
3. ⚠️ `@All` obligatoriu pentru `List<Interface>`
4. ⚠️ **SpEL nu există** nicăieri
5. ⚠️ **pointcut-uri nu există** — adnotezi fiecare metodă
6. ⚠️ `readOnly=true` nu există
7. ⚠️ **rollback tăcut** pe tranzacție rollback-only
8. ⚠️ `@PathParam("id")` cere numele explicit
9. ⚠️ grupurile de validare nu merg declarativ
10. ⚠️ profilurile se decid **la build**
11. ⭐ self-invocation merge (capcană la drumul invers)
12. ⭐ context propagation gratuit, Dev Services, Dev UI, **fail la build** în loc de tăcere în prod

Punți de migrare (`quarkus-spring-di`, `-web`, `-data-jpa`) există și înțeleg adnotările Spring — bune ca pas intermediar, proaste ca stare finală. Detalii în [DIFFERENCES.md](DIFFERENCES.md).
