-- Spring: spring.jpa.hibernate.ddl-auto=create + data.sql
-- Quarkus: quarkus.hibernate-orm.sql-load-script=import.sql (default: import.sql, doar in dev/test)

insert into Teacher(id, name) values (1, 'Victor Rentea');
insert into Teacher(id, name) values (2, 'Josh Long');

insert into Training(id, name, description, teacher_id, startDate, version) values (1, 'Spring Deep Dive', '3 zile', 1, '2026-07-27', 0);
insert into Training(id, name, description, teacher_id, startDate, version) values (2, 'Quarkus for Spring devs', '1 zi', 1, '2026-07-29', 0);

alter sequence Teacher_SEQ restart with 50;
alter sequence Training_SEQ restart with 50;

insert into MyEntity(id, name) values (1, 'INITIAL');
insert into MyEntity_tags(MyEntity_id, tag) values (1, 'tag1');
insert into MyEntity_tags(MyEntity_id, tag) values (1, 'tag2');
alter sequence MyEntity_SEQ restart with 50;

-- i_panache: ⚠️ tabelul e app_user, nu user (USER e cuvant rezervat in H2 si in Postgres)
insert into app_user(id, name, email) values (1, 'Ana', 'ana@gmail.com');
insert into app_user(id, name, email) values (2, 'Bogdan', 'bogdan@gmail.com');
insert into app_user(id, name, email) values (3, 'Cristi', 'cristi@yahoo.com');
alter sequence app_user_SEQ restart with 50;
