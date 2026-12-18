# school-spring-cloud

[![CI](https://github.com/romaricawesso/school-spring-cloud/actions/workflows/ci.yml/badge.svg)](https://github.com/romaricawesso/school-spring-cloud/actions/workflows/ci.yml)

Application de gestion scolaire en **microservices** avec **Spring Boot 4** et **Spring Cloud**.

Le projet contient :

- **getewayserver** : la passerelle API (Spring Cloud Gateway). C'est le **point d'entrée unique** : les clients n'appellent que `http://localhost:8080`, et la passerelle transmet chaque requête au bon service
- **configserver** : le serveur de configuration centralisée (Spring Cloud Config). Il fournit à chaque service ses propriétés, par profil (`qa`, `prod`…)
- **eurekaserver** : l'annuaire des services (Eureka). Chaque service s'y enregistre, et les autres le retrouvent par son nom
- **departement-service** gère les départements (Informatique, Mathématiques…)
- **teacher-service** gère les enseignants et récupère les informations de leur département auprès du `departement-service` via **OpenFeign**

Chaque service métier a sa propre base de données.

---

## Architecture

```
                         Client (Postman, navigateur, front-end)
                                        │
                                        │  http://localhost:8080/api/...
                                        ▼
                         ┌──────────────────────────────┐
                         │         getewayserver        │
                         │           port 8080          │
                         │   routage + load balancing   │
                         │   + retry en cas de panne    │
                         └──────┬────────────────┬──────┘
               /api/teachers/** │                │ /api/departements/**
                                ▼                ▼
   ┌──────────────────────────┐   OpenFeign   ┌──────────────────────────┐
   │     teacher-service      │──────────────►│   departement-service    │
   │        port 8083         │  GET /api/    │  port 8082 (+ 8089, ...) │
   │  H2 : teacher-db         │  departements │  H2 : departement-db     │
   └────────────┬─────────────┘  /code/{code} └────────────┬─────────────┘
                │                                          │
                └────────────────────┬─────────────────────┘
                                     │  1. lisent leur configuration au démarrage
                                     │  2. s'enregistrent + lisent le registre
                  ┌──────────────────┴──────────────────┐
                  ▼                                     ▼
  ┌──────────────────────────────┐       ┌──────────────────────────────┐
  │         configserver         │       │         eurekaserver         │
  │          port 8888           │       │          port 8761           │
  │  configuration centralisée   │       │    annuaire des services     │
  │      profils qa / prod       │       │     instances + adresses     │
  └──────────────────────────────┘       └──────────────────────────────┘

  La passerelle (getewayserver) lit aussi sa configuration et s'enregistre dans Eureka.
```

Aucun service ne connaît l'adresse d'un autre : la passerelle (`lb://departement-service`) et OpenFeign (`@FeignClient(name = "departement-service")`) demandent à Eureka la liste des instances à partir du **nom** du service, puis répartissent les appels entre elles.

Chaque service métier est organisé en couches :

```
controller/      → endpoints REST (reçoit / renvoie des DTO)
service/         → interface du service
service/impl/    → logique métier + conversion entité ↔ DTO
repository/      → accès à la base (Spring Data JPA)
entities/        → entités JPA (tables)
dto/             → objets échangés avec le client
exceptions/      → exceptions métier + @RestControllerAdvice
client/          → client OpenFeign (teacher-service uniquement)
```

---

## Technologies

| Technologie | Utilisation |
|---|---|
| Java 21 | langage |
| Spring Boot 4.2 | base des microservices |
| Spring Cloud 2026.0 | Gateway, Config Server + clients, Eureka (serveur + clients), OpenFeign, LoadBalancer |
| Spring Retry | nouvel essai sur une autre instance en cas de panne (teacher-service) |
| Resilience4j | circuit breaker sur les appels teacher-service → departement-service |
| Spring Data JPA | accès aux données |
| H2 | base de données en mémoire |
| MySQL | base persistante, dans Docker (profil `mysql`) |
| Spring Cloud Bus + RabbitMQ | refresh à chaud de la configuration sur toutes les instances, dans Docker |
| Spring Cloud Config Monitor | endpoint `/monitor` : refresh automatique sur webhook GitHub, seulement pour les services modifiés |
| Lombok | réduction du code (getters, builders…) |
| Maven | build (wrapper `mvnw` inclus dans chaque service) |

---

## Ports

| Service | Port |
|---|---|
| getewayserver | **8080** |
| eurekaserver | 8761 |
| departement-service | 8082 (2ᵉ instance en local : 8089 ; dans Docker : 8084 et 8085) |
| teacher-service | 8083 (dans Docker, 2ᵉ instance : 8086) |
| configserver | 8888 |
| mysql (Docker uniquement) | 3306 |
| rabbitmq (Docker uniquement) | 5672 (AMQP), 15672 (console web) |

---

## Lancer le projet

**Prérequis :** Java 21. Maven n'est pas nécessaire grâce au wrapper `mvnw`.

Lancer les services **dans cet ordre** :

```bash
# Terminal 0 : la configuration en premier
cd configserver
./mvnw spring-boot:run

# Terminal 1 : l'annuaire
cd eurekaserver
./mvnw spring-boot:run

# Terminal 2
cd departement-service
./mvnw spring-boot:run

# Terminal 3
cd teacher-service
./mvnw spring-boot:run

# Terminal 4 : la passerelle en dernier
cd getewayserver
./mvnw spring-boot:run
```

Sous Windows (cmd / PowerShell), utiliser `mvnw.cmd` à la place de `./mvnw`.

On peut aussi lancer `ConfigserverApplication`, `EurekaserverApplication`, `DepartementServiceApplication`, `TeacherServiceApplication` puis `GetewayserverApplication` directement depuis IntelliJ. Si IntelliJ affiche *« module not specified »* ou *« Java file is located outside of the module source root »*, faire un clic droit sur le `pom.xml` du service → **Add as Maven Project**.

Le tableau de bord Eureka est sur **http://localhost:8761** : `DEPARTEMENT-SERVICE`, `TEACHER-SERVICE` et `GETEWAYSERVER` doivent y apparaître.

> Juste après le démarrage, il faut attendre **quelques secondes** (environ 5 à 10 s) que les services se voient dans Eureka. Pendant ce temps, la passerelle peut répondre 503 et `depName` peut valoir `null`.

### Lancer une 2ᵉ instance de departement-service

Pour la répartition de charge et la tolérance aux pannes :

```bash
cd departement-service
./mvnw clean package -DskipTests
java -jar target/departement-service-0.0.1-SNAPSHOT.jar --server.port=8089
```

Les deux instances apparaissent dans Eureka sous `DEPARTEMENT-SERVICE`, et les appels sont répartis entre elles. Chaque instance a sa propre base H2 en mémoire.

### Données de test

Au démarrage, un `CommandLineRunner` insère des données de test :

| departement-service | teacher-service |
|---|---|
| INFO – Informatique | Jean Dupont (INFO) |
| MATH – Mathematiques | Marie Curie (PHY) |
| PHY – Physique | Albert Einstein (MATH) |

> Les bases H2 sont **en mémoire** : elles sont vidées à chaque arrêt et remplies à nouveau au démarrage.

### Lancer avec Docker (optionnel)

> Docker n'est pas installé sur la machine de développement (Windows Server dans une machine virtuelle, sans virtualisation imbriquée). Ces fichiers sont testés **par la CI** : à chaque push, GitHub lance `docker compose up` et vérifie toute l'architecture (voir *Intégration continue*). Pour les lancer soi-même, il faut une machine avec Docker Desktop (Windows 10/11, macOS) ou Docker Engine (Linux).

Chaque service a son `Dockerfile`, qui compile le projet avec Maven dans l'image : Java et Maven n'ont pas besoin d'être installés. Le fichier `docker-compose.yml` à la racine lance **11 conteneurs** dans le bon ordre : mysql + rabbitmq → configserver → eurekaserver → departement-service → departement-service-2/-3 + teacher-service → teacher-service-2 + getewayserver.

```bash
docker compose up --build     # 1er lancement : quelques minutes (compilation des 5 images)
docker compose ps             # état des conteneurs
docker compose logs -f teacher-service
docker compose stop departement-service-2   # test de tolérance aux pannes
docker compose down           # tout arrêter (les données MySQL sont gardées)
docker compose down -v        # tout arrêter ET vider la base MySQL
```

Les liens restent les mêmes : `http://localhost:8080/api/...` (passerelle), `http://localhost:8761` (Eureka), `http://localhost:8888` (Config Server).

#### Plusieurs instances : load balancing et scalabilité

Pour répartir la charge et tenir une panne, les services métier tournent en **plusieurs instances** :

| Service | Conteneurs | Ports sur la machine |
|---|---|---|
| departement-service | `departement-service`, `departement-service-2`, `departement-service-3` | 8082, 8084, 8085 |
| teacher-service | `teacher-service`, `teacher-service-2` | 8083, 8086 |
| getewayserver | `getewayserver` (point d'entrée unique) | 8080 |

- **Même image, même configuration** : dans `docker-compose.yml`, chaque service a un modèle (`x-departement-service`, `x-teacher-service`). Une instance de plus ne prend que quelques lignes : un nom, un port sur la machine, un `depends_on`.
- **Même port dans le conteneur** (8082 ou 8083), **port différent sur la machine** : `"8084:8082"`, `"8085:8082"`...
- Toutes les instances **s'enregistrent dans Eureka sous le même nom**. Le tableau de bord http://localhost:8761 affiche 3 instances de `DEPARTEMENT-SERVICE` et 2 de `TEACHER-SERVICE`.
- **Répartition** : la passerelle (`lb://...`) et OpenFeign demandent la liste des instances à Eureka et les appellent **à tour de rôle** (*round robin*). Sur 30 appels via la passerelle, chacune des 3 instances de departement-service en reçoit 10.
- **Instances interchangeables** : elles partagent la même base MySQL (`departement_db` ou `teacher_db`) et ne gardent aucun état en mémoire. N'importe laquelle peut répondre à n'importe quelle requête.
- **Démarrage échelonné** : la 1ʳᵉ instance démarre seule et crée les tables et les données de test, puis les autres démarrent. On évite ainsi les doublons.
- **Panne d'une instance** : le retry de la passerelle et de teacher-service bascule sur une autre instance (voir *Tolérance aux pannes*). La passerelle abandonne une connexion au bout de 2 s (`httpclient.connect-timeout`, 45 s par défaut) avant de réessayer ailleurs.

Pour voir la répartition, compter les requêtes reçues par chaque instance avec Actuator :

```bash
curl -G http://localhost:8084/actuator/metrics/http.server.requests --data-urlencode "tag=uri:/api/departements"
```

> La passerelle reste en **une seule instance** : les clients n'appellent qu'un seul port (8080). Pour la multiplier, il faudrait un répartiteur devant elle (nginx, ou le load balancer d'un cloud).

#### Base de données MySQL

Dans Docker, departement-service et teacher-service utilisent **MySQL** au lieu de H2 : les données sont **persistantes**. Elles survivent à un redémarrage, et sont stockées dans le volume Docker `mysql-data`.

- **Un seul serveur MySQL** (image officielle `mysql:8.4`, téléchargée automatiquement), avec **une base par service** : `departement_db` et `teacher_db`, créées au premier démarrage.
- Les **instances d'un même service partagent sa base** : les 3 instances de departement-service utilisent `departement_db`, les 2 de teacher-service utilisent `teacher_db`. Un département créé sur l'une est visible sur les autres (avec H2, chaque instance a sa propre base en mémoire).
- C'est le **profil `mysql`** des `application.yaml` qui remplace H2. `docker-compose.yml` l'active avec `SPRING_PROFILES_ACTIVE=mysql`. Sans ce profil (IntelliJ, `java -jar`), les services gardent H2.
- Les données de test ne sont insérées que si la table est vide, pour ne pas les dupliquer à chaque redémarrage.
- MySQL est accessible depuis la machine sur `localhost:3306` (utilisateur `root`, mot de passe `root` : valeurs de démonstration), par exemple avec DBeaver ou MySQL Workbench, ou en ligne de commande :

```bash
docker compose exec mysql mysql -uroot -proot -e "SELECT * FROM departement_db.departement"
```

Dans Docker, un conteneur ne peut pas joindre les autres par `localhost`, mais par le **nom du service**. Les `application.yaml` lisent donc des variables, fixées par `docker-compose.yml` :

| Variable | Dans Docker | Valeur par défaut (hors Docker) |
|---|---|---|
| `CONFIG_SERVER_URL` | `http://configserver:8888` | `http://localhost:8888` |
| `EUREKA_URL` | `http://eurekaserver:8761/eureka` | `http://localhost:8761/eureka` |
| `DB_HOST` (profil `mysql`) | `mysql` | `localhost` |
| `DB_USERNAME` / `DB_PASSWORD` | `root` / `root` | `root` / `root` |

Le Config Server lit `config-repo` sur GitHub : le conteneur a besoin d'Internet.

---

## Endpoints (via la passerelle)

Tous les appels passent par **`http://localhost:8080`**. La passerelle choisit l'instance du service dans Eureka.

### Départements — `http://localhost:8080/api/departements`

| Méthode | URL | Description | Code |
|---|---|---|---|
| `POST` | http://localhost:8080/api/departements | créer un département | 201 |
| `GET` | http://localhost:8080/api/departements | lister les départements | 200 |
| `GET` | http://localhost:8080/api/departements/{id} | trouver par id (ex. `/1`) | 200 |
| `GET` | http://localhost:8080/api/departements/code/{depCode} | trouver par code (ex. `/code/INFO`) | 200 |
| `GET` | http://localhost:8080/api/departements/version | version (`build.version`, Config Server) | 200 |
| `GET` | http://localhost:8080/api/departements/author | auteur (`author.*`, Config Server, selon le profil) | 200 |
| `PUT` | http://localhost:8080/api/departements/{id} | modifier | 200 |
| `DELETE` | http://localhost:8080/api/departements/{id} | supprimer | 204 |

Exemple de body pour `POST` / `PUT` :

```json
{ "depName": "Chimie", "depCode": "CHIM" }
```

### Enseignants — `http://localhost:8080/api/teachers`

| Méthode | URL | Description | Code |
|---|---|---|---|
| `POST` | http://localhost:8080/api/teachers | créer un enseignant | 201 |
| `GET` | http://localhost:8080/api/teachers | lister les enseignants | 200 |
| `GET` | http://localhost:8080/api/teachers/{id} | trouver par id | 200 |
| `GET` | http://localhost:8080/api/teachers/lastname/{lastName} | chercher par nom, insensible à la casse (ex. `/lastname/Dupont`) | 200 |
| `GET` | http://localhost:8080/api/teachers/{id}/departement | enseignant + département complet (appel OpenFeign) | 200 |
| `GET` | http://localhost:8080/api/teachers/version | version (`build.version`, Config Server) | 200 |
| `GET` | http://localhost:8080/api/teachers/author | auteur (`author.*`, Config Server, selon le profil) | 200 |
| `PUT` | http://localhost:8080/api/teachers/{id} | modifier | 200 |
| `DELETE` | http://localhost:8080/api/teachers/{id} | supprimer | 204 |

Exemple de body pour `POST` / `PUT` :

```json
{ "firstName": "Paul", "lastName": "Martin", "depCode": "INFO" }
```

Exemple de réponse : le `depName` est récupéré auprès du `departement-service` via OpenFeign.

```json
{ "id": 1, "firstName": "Jean", "lastName": "Dupont", "depCode": "INFO", "depName": "Informatique" }
```

Si le département n'existe pas ou si le `departement-service` est arrêté, `depName` vaut `null`, mais la réponse est quand même renvoyée.

### Routes automatiques par nom de service

Grâce au *discovery locator*, chaque service enregistré dans Eureka est aussi joignable avec son nom en préfixe :

- http://localhost:8080/departement-service/api/departements
- http://localhost:8080/teacher-service/api/teachers

> Ces routes exposent **tous** les services présents dans Eureka. Pour ne garder que les routes explicites, voir le profil `routes-only` dans `getewayserver/application-example.yaml`.

### Accès direct aux services (debug uniquement)

| Service | URL directe |
|---|---|
| departement-service | http://localhost:8082/api/departements (2ᵉ instance en local : 8089 ; dans Docker : 8084 et 8085) |
| teacher-service | http://localhost:8083/api/teachers (dans Docker, 2ᵉ instance : 8086) |

---

## Supervision

| Lien | Contenu |
|---|---|
| http://localhost:8761 | tableau de bord Eureka (instances enregistrées) |
| http://localhost:8080/actuator/gateway/routes | routes actives de la passerelle |
| http://localhost:8888/departement-service/qa | configuration servie par le Config Server (service + profil) |

### Actuator

En développement, **tous les endpoints Actuator sont exposés** dans les 5 services (`management.endpoints.web.exposure.include: "*"`), avec le détail de santé de chaque composant (`health.show-details: always`).

| Service | Liste des endpoints | Santé | Infos |
|---|---|---|---|
| configserver | http://localhost:8888/actuator | http://localhost:8888/actuator/health | http://localhost:8888/actuator/info |
| eurekaserver | http://localhost:8761/actuator | http://localhost:8761/actuator/health | http://localhost:8761/actuator/info |
| departement-service | http://localhost:8082/actuator | http://localhost:8082/actuator/health | http://localhost:8082/actuator/info |
| teacher-service | http://localhost:8083/actuator | http://localhost:8083/actuator/health | http://localhost:8083/actuator/info |
| getewayserver | http://localhost:8080/actuator | http://localhost:8080/actuator/health | http://localhost:8080/actuator/info |

Endpoints utiles (à ajouter après `/actuator` sur le port du service, ex. http://localhost:8082/actuator/env) :

| Endpoint | Contenu |
|---|---|
| `/health` | état détaillé : base H2, disque, Config Server, Eureka |
| `/info` | version de Java, système d'exploitation |
| `/env` | toutes les propriétés et leur source (Config Server, `application.yaml`…) |
| `/configprops` | les `@ConfigurationProperties` (ex. `author`) |
| `/beans` | tous les beans Spring |
| `/mappings` | toutes les routes REST du service |
| `/metrics` | métriques (mémoire, requêtes HTTP…), ex. `/metrics/jvm.memory.used` |
| `/loggers` | niveaux de log, modifiables à chaud |
| `/threaddump` | état des threads |
| `/refresh` | **`POST`** : recharge la configuration depuis le Config Server (clients du Config Server) |
| `/gateway/routes` | routes de la passerelle (getewayserver uniquement) |
| `/circuitbreakers` | état du circuit breaker (teacher-service uniquement) |

**Recharger la configuration sans redémarrer** : après un `push` dans `config-repo` :

```powershell
curl.exe -X POST http://localhost:8082/actuator/refresh
```

Les `@ConfigurationProperties` (ex. `/api/departements/author`) prennent la nouvelle valeur aussitôt. Les champs `@Value` (ex. `/api/departements/version`) nécessitent un redémarrage ou l'annotation `@RefreshScope`.

> En production, limiter l'exposition à `health,info` : `/env` et `/configprops` affichent toute la configuration.

---

## Tolérance aux pannes

Quand une instance de `departement-service` tombe, les appels continuent de réussir grâce à deux mécanismes :

1. **Nouvel essai sur une autre instance**
   - dans la **passerelle** : filtre `Retry` sur les `GET` (2 essais) en cas d'erreur réseau ou de réponse 502 / 503 / 504 ;
   - dans **teacher-service** : `spring-retry` + `spring.cloud.loadbalancer.retry`, pour que l'appel OpenFeign reparte vers une autre instance.
2. **Délais Eureka raccourcis** pour retirer vite les instances mortes :

| Réglage | Valeur | Défaut |
|---|---|---|
| heartbeat des services | 5 s | 30 s |
| instance déclarée morte après | 15 s sans heartbeat | 90 s |
| relecture du registre par les clients | 5 s | 30 s |
| nettoyage du registre (serveur Eureka) | 5 s | 60 s |
| cache des instances du load balancer | 5 s | 35 s |

**Test réalisé** (2 instances de `departement-service`, l'une arrêtée brutalement) :

| | Avant | Après |
|---|---|---|
| Appels en erreur après la panne | ~1 sur 2 (503) pendant ~3 min 40 s | **aucun** (40 appels sur 40 réussis) |
| Retrait de l'instance morte dans Eureka | ~3 min 30 s | **~30 s** |

> Seuls les `GET` sont rejoués automatiquement. Les `POST`, `PUT` et `DELETE` passent par la passerelle, mais sans nouvel essai, pour ne pas risquer de créer ou supprimer deux fois la même chose.

### Circuit breaker (Resilience4j)

Le retry gère **une instance** en panne. Quand **tout** le `departement-service` est en panne, le **circuit breaker** de `teacher-service` prend le relais.

Comme un disjoncteur électrique : après trop d'échecs, il **ouvre le circuit**. Pendant un moment, `teacher-service` n'appelle plus du tout `departement-service` et renvoie **tout de suite** une réponse de repli, au lieu de faire attendre chaque requête. Ça protège `teacher-service` (pas de requêtes bloquées) et laisse `departement-service` redémarrer tranquillement.

```
   FERMÉ ──(≥ 50 % d'échecs sur les 10 derniers appels)──► OUVERT
     ▲                                                       │ après 10 s
     └──(3 appels de test réussis)── MI-OUVERT ◄─────────────┘
```

**Réponses de repli** (`client/DepartementServiceCaller.java`) :

| Endpoint | Pendant la panne / circuit ouvert |
|---|---|
| `GET /api/teachers/{id}/departement` | **503** `"Le departement-service est indisponible (circuit ouvert), réessayez plus tard"` |
| `GET /api/teachers`, `/api/teachers/{id}`… | **200**, enseignants renvoyés avec `depName: null` |

Un département **inexistant** (404) n'est pas une panne : il ne compte pas comme un échec (`ignore-exceptions`).

**Réglages** (`teacher-service/src/main/resources/application.yaml`) :

```yaml
resilience4j:
  circuitbreaker:
    instances:
      departementService:
        sliding-window-size: 10                   # on juge sur les 10 derniers appels
        minimum-number-of-calls: 5                # pas de décision avant 5 appels
        failure-rate-threshold: 50                # >= 50 % d'échecs -> OUVERT
        wait-duration-in-open-state: 10s          # puis MI-OUVERT
        permitted-number-of-calls-in-half-open-state: 3
        ignore-exceptions:
          - feign.FeignException$NotFound         # un 404 n'est pas une panne
  timelimiter:
    instances:
      departementService:
        timeout-duration: 5s                      # appel plus long = échec (défaut 1 s)
```

**Voir l'état du circuit :**

- http://localhost:8083/actuator/circuitbreakers : état (`CLOSED`, `OPEN`, `HALF_OPEN`), taux d'échec, appels refusés
- http://localhost:8083/actuator/health : composant `circuitBreakers` (`UP` ou `CIRCUIT_OPEN`)

**Test réalisé** (`departement-service` arrêté brutalement, puis relancé) :

| Étape | Résultat |
|---|---|
| appels 1 à 4 | 503 en **5 s** chacun (limite de temps atteinte), puis circuit **OPEN** |
| appels suivants | 503 en **0,01 s** : plus aucun appel envoyé à `departement-service` |
| liste des enseignants | 200, `depName: null` |
| `departement-service` relancé | **HALF_OPEN** → appels de test réussis → **CLOSED** (~7 s) |
| 6 appels sur un département inexistant | 6 × 404, **0 échec compté**, circuit resté fermé |

---

## Gestion des erreurs

Les erreurs sont interceptées par un `@RestControllerAdvice` (`GlobalExceptionHandler`) et renvoyées dans un format JSON commun :

```json
{
  "timestamp": "2026-12-01T16:13:08.96",
  "status": 404,
  "error": "Not Found",
  "message": "Enseignant introuvable avec l'id 99",
  "path": "/api/teachers/99"
}
```

| Code | Quand |
|---|---|
| **400** | données invalides (voir *Validation des données* ci-dessous), ou corps JSON absent ou mal formé |
| **404** | département ou enseignant introuvable, ou URL inexistante |
| **405** | méthode HTTP non supportée (ex. `DELETE /api/teachers`) |
| **409** | code de département déjà utilisé, ou enseignant avec le même prénom et nom déjà existant |
| **503** | aucune instance du service appelé ne répond (via la passerelle, ou `GET /api/teachers/{id}/departement`), ou circuit breaker ouvert |
| **500** | erreur imprévue |

### Validation des données

Les DTO reçus en `POST` et `PUT` sont vérifiés avec Bean Validation (`spring-boot-starter-validation`). Les règles sont des annotations sur les champs du DTO, et `@Valid` dans le controller déclenche la vérification.

| DTO | Champ | Règle |
|---|---|---|
| `DepartementRequestDTO` | `depName` | obligatoire, de 2 à 100 caractères |
| | `depCode` | obligatoire, de 2 à 10 lettres majuscules ou chiffres (ex. `INFO`) |
| `TeacherRequestDTO` | `firstName` | obligatoire, 50 caractères au plus |
| | `lastName` | obligatoire, 50 caractères au plus |
| | `depCode` | facultatif ; s'il est donné, même format que ci-dessus |

Si une règle n'est pas respectée, la réponse est un **400** avec la liste des erreurs par champ :

```json
{
  "timestamp": "2026-12-10T14:34:05.61",
  "status": 400,
  "error": "Bad Request",
  "message": "Les données envoyées ne sont pas valides",
  "path": "/api/departements",
  "errors": {
    "depCode": "Le code du département est obligatoire",
    "depName": "Le nom du département est obligatoire"
  }
}
```

---

## Consoles H2

La passerelle ne gère pas la console H2 : l'ouvrir directement sur le port de l'instance voulue (chaque instance a sa propre base).

| Service | URL | JDBC URL | User | Mot de passe |
|---|---|---|---|---|
| teacher-service | http://localhost:8083/h2-console | `jdbc:h2:mem:teacher-db` | `sa` | *(vide)* |
| departement-service | http://localhost:8082/h2-console | `jdbc:h2:mem:departement-db` | `sa` | *(vide)* |

> Avec Spring Boot 4, la console H2 nécessite la dépendance `spring-boot-h2console` (présente dans les deux services).

---

## Configuration

Chaque service a son `src/main/resources/application.yaml` :

- **Config Server** : `optional:configserver:http://localhost:8888`. Le service démarre même si le Config Server n'est pas lancé : il utilise alors les valeurs de secours de son `application.yaml`.
- **Eureka** : chaque service s'enregistre sur `http://localhost:8761/eureka`. Le `teacher-service` trouve le `departement-service` par son nom : `@FeignClient(name = "departement-service")`, sans URL en dur.
- **eurekaserver** : `register-with-eureka: false` et `fetch-registry: false` (c'est le serveur lui-même). `enable-self-preservation: false` en dev, pour que les services arrêtés disparaissent vite du tableau de bord.
- **getewayserver** : routes sous `spring.cloud.gateway.server.webflux.routes` (préfixe utilisé depuis Spring Cloud 2025) :

```yaml
routes:
  - id: departement-service
    uri: lb://departement-service      # lb:// = résolution via Eureka + répartition de charge
    predicates:
      - Path=/api/departements/**
  - id: teacher-service
    uri: lb://teacher-service
    predicates:
      - Path=/api/teachers/**
```

### Config Server

Le `configserver` est en mode **git** : il lit ses fichiers dans le dépôt GitHub **[romaricawesso/config-repo](https://github.com/romaricawesso/config-repo)** (branche `main`).

```yaml
spring:
  cloud:
    config:
      server:
        git:
          uri: https://github.com/romaricawesso/config-repo.git
          default-label: main
          clone-on-start: true
```

Le dépôt est cloné localement dans le dossier `config-repo/` du projet. Ce dossier a **son propre Git** (relié à `config-repo` sur GitHub) et il est exclu du dépôt principal par le `.gitignore`.

```
config-repo/                        ← dépôt Git séparé : github.com/romaricawesso/config-repo
├── departement-service.yaml        ← valeurs communes (build, author)
├── departement-service-qa.yaml     ← profil qa
├── departement-service-prod.yaml   ← profil prod
├── teacher-service.yaml
├── teacher-service-qa.yaml
└── teacher-service-prod.yaml
```

Nom des fichiers : `<spring.application.name>-<profil>.yaml`. Les valeurs du Config Server sont **prioritaires** sur le `application.yaml` local du service.

Modifier une valeur :

```bash
cd config-repo
# modifier le fichier YAML, puis :
git commit -am "Nouvelle valeur pour ..."
git push
```

Le configserver relit GitHub à chaque requête. Pour que les services prennent la nouvelle valeur : **refresh à chaud** avec Spring Cloud Bus dans Docker (voir ci-dessous), sinon **redémarrer le service** concerné (pas le configserver).

> Après un nouveau clone de `school-spring-cloud`, le dossier `config-repo/` est absent (il est ignoré). Pour l'obtenir : `git clone https://github.com/romaricawesso/config-repo.git`. Il n'est pas nécessaire pour lancer le projet : le configserver lit directement GitHub.

Choisir le profil d'un service :

- IntelliJ : *Edit Configuration* → **Active profiles** → `qa` ou `prod`
- ligne de commande : `java -jar target/departement-service-0.0.1-SNAPSHOT.jar --spring.profiles.active=qa`

Voir ce que reçoit un service : http://localhost:8888/departement-service/default, http://localhost:8888/departement-service/qa, http://localhost:8888/teacher-service/prod…

| Profil actif | `GET /api/departements/author` |
|---|---|
| aucun | `romaric musk` |
| `qa` | `romaric musk [QA]` |
| `prod` | `romaric musk[PROD]` |
| Config Server arrêté | `romaric musk` (valeurs de secours locales) |

### Refresh à chaud (Spring Cloud Bus + RabbitMQ)

Sans le Bus, une nouvelle valeur dans `config-repo` demande de redémarrer chaque service, ou d'appeler `POST /actuator/refresh` sur **chacune** des 5 instances. Avec **Spring Cloud Bus**, **un seul appel** sur le Config Server suffit : il publie un message dans **RabbitMQ**, et toutes les instances le reçoivent et rechargent leur configuration, **sans redémarrage**.

```
   POST :8888/actuator/busrefresh
               │
               ▼
        ┌──────────────┐   publie    ┌──────────┐   diffuse à toutes les instances
        │ configserver │ ──────────► │ RabbitMQ │ ──────────┬──────────┬──────────┬──────────┐
        └──────────────┘             └──────────┘           ▼          ▼          ▼          ▼
                                     departement-service ×3 (8082, 8084, 8085)   teacher-service ×2 (8083, 8086)
                                     → chacune relit sa configuration auprès du Config Server
```

Mise à jour d'une valeur, dans Docker :

```bash
# 1. modifier la valeur dans config-repo
cd config-repo
# ... modifier teacher-service.yaml (ex. author.name), puis :
git commit -am "Nouvel auteur" && git push

# 2. un seul appel : toutes les instances se rechargent
curl -X POST http://localhost:8888/actuator/busrefresh

# 3. nouvelle valeur, sans redémarrage
curl http://localhost:8080/api/teachers/author
```

Ce qu'il a fallu mettre en place :

| Élément | Où | Rôle |
|---|---|---|
| `spring-cloud-starter-bus-amqp` | `pom.xml` de configserver, departement-service et teacher-service | client du Bus sur RabbitMQ |
| conteneur `rabbitmq` (`rabbitmq:4-management`) | `docker-compose.yml` | le broker de messages ; console web sur http://localhost:15672 (`guest` / `guest`) |
| `spring.cloud.bus.enabled: ${BUS_ENABLED:false}` | `application.yaml` des 3 services | Bus actif **dans Docker** (`BUS_ENABLED=true`). Désactivé par défaut : les services démarrent sans RabbitMQ (IntelliJ, tests) |
| `spring.rabbitmq.host: ${RABBITMQ_HOST:localhost}` | `application.yaml` des 3 services | adresse de RabbitMQ (`rabbitmq` dans Docker) |
| `@RefreshScope` | `DepartementController`, `TeacherController` | recrée le controller après un refresh pour relire `@Value("${build.version}")` |

- Les classes `@ConfigurationProperties` (`AuthorProperties`) se mettent à jour **toutes seules**, sans `@RefreshScope`.
- Seules les valeurs lues dans `config-repo` changent à chaud. Une modification du `application.yaml` local, ou de réglages comme `server.port` ou `spring.datasource`, demande toujours un redémarrage.
- Pour tester sans toucher à `config-repo`, `busenv` envoie une valeur à toutes les instances. Elle est gardée en mémoire et perdue au redémarrage :
  ```bash
  curl -X POST http://localhost:8888/actuator/busenv -H "Content-Type: application/json"        -d '{"name":"author.name","value":"Nouvel auteur"}'
  ```
- Hors Docker (IntelliJ), le Bus est désactivé, car aucun RabbitMQ ne tourne sur la machine de développement. Pour l'activer, il faut un RabbitMQ sur `localhost:5672` et la variable `BUS_ENABLED=true` sur chaque service.
- Pour un refresh **automatique** à chaque `git push`, voir *Config Monitor* ci-dessous.

#### Refresh automatique à chaque `git push` (Spring Cloud Config Monitor)

Avec **Config Monitor**, on n'a même plus besoin d'appeler `busrefresh` : GitHub prévient le Config Server à chaque `git push` dans `config-repo`.

```
git push (config-repo)
      │  webhook GitHub : POST /monitor  (fichiers modifiés + signature HMAC)
      ▼
┌──────────────┐   « teacher-service.yaml modifié »   ┌──────────┐
│ configserver │ ───────────────────────────────────► │ RabbitMQ │ ──► teacher-service ×2 seulement
│   /monitor   │   refresh destiné à teacher-service  └──────────┘     (departement-service ne bouge pas)
└──────────────┘
```

- **Dépendance** : `spring-cloud-config-monitor` dans le Config Server. Elle ajoute l'endpoint `POST /monitor` (endpoint MVC, pas Actuator).
- **Refresh ciblé** : le monitor déduit les services concernés du **nom des fichiers modifiés** (`teacher-service.yaml` → `teacher-service`, `departement-service-qa.yaml` → `departement-service`), puis publie le refresh sur le Bus **pour ces services seulement**. `busrefresh`, lui, recharge tout le monde.
- **Sécurité** : GitHub signe chaque webhook avec un **secret partagé** (en-tête `X-Hub-Signature-256`, HMAC-SHA256 du corps). Le monitor vérifie la signature et répond **403** si elle est fausse. Le secret se règle avec `spring.cloud.config.server.monitor.github.webhook-secret`, qui vaut `MONITOR_WEBHOOK_SECRET` dans Docker (`monitor-demo-secret`, valeur de démonstration).

Brancher le vrai webhook sur GitHub (dépôt `config-repo` → **Settings → Webhooks → Add webhook**) :

| Champ | Valeur |
|---|---|
| Payload URL | `https://<adresse publique du config server>/monitor` |
| Content type | `application/json` |
| Secret | la valeur de `MONITOR_WEBHOOK_SECRET` |
| Événements | *Just the push event* |

> GitHub doit pouvoir **joindre** le Config Server depuis Internet. Notre VM n'a pas d'adresse publique : il faudrait déployer le Config Server, ou ouvrir un tunnel (ngrok, smee.io) sur une machine qui fait tourner Docker. La CI vérifie donc le monitor en **jouant le rôle de GitHub** : elle envoie le même webhook, signé avec `openssl`.

Tester à la main (Docker lancé) :

```bash
BODY='{"commits":[{"modified":["teacher-service.yaml"]}]}'
SIG=$(printf '%s' "$BODY" | openssl dgst -sha256 -hmac monitor-demo-secret | sed 's/^.* //')
curl -X POST http://localhost:8888/monitor -H "Content-Type: application/json"      -H "X-Github-Event: push" -H "X-Hub-Signature-256: sha256=$SIG" -d "$BODY"
# réponse : ["teacher-service","teacher"]  -> les instances de teacher-service se rechargent
```

### Fichiers d'exemple

Chaque module contient un **`application-example.yaml`** à sa racine. Ces fichiers ne sont **pas chargés** par Spring Boot : ils servent de référence, avec la configuration expliquée ligne par ligne et des variantes sous forme de profils.

| Fichier | Profils d'exemple |
|---|---|
| `eurekaserver/application-example.yaml` | `prod`, cluster `peer1` / `peer2` |
| `departement-service/application-example.yaml` | `instance2` (port 8089), `mysql`, `prod` |
| `teacher-service/application-example.yaml` | `instance2` (port 8090), `debug-feign`, `prod`, délais Feign |
| `getewayserver/application-example.yaml` | `exemples-routes` (RewritePath, StripPrefix, en-têtes, circuit breaker), `cors`, `routes-only` |

Pour essayer un fichier d'exemple tel quel :

```bash
java -jar target/getewayserver-0.0.1-SNAPSHOT.jar \
  --spring.config.location=file:./application-example.yaml \
  --spring.profiles.active=exemples-routes,cors
```

---

## Tests

```bash
cd departement-service   # ou teacher-service
./mvnw test
```

| Classe de test | Type | Ce qui est vérifié |
|---|---|---|
| `DepartementServiceImplTest` | unitaire (Mockito) | création, doublon de code (409), introuvable (404), modification, suppression |
| `DepartementControllerTest` | `@WebMvcTest` | codes HTTP 201 / 400 / 404 / 409, erreurs de validation par champ, JSON mal formé |
| `DepartementRepositoryTest` | `@DataJpaTest` (H2) | `findByDepCode` |
| `TeacherServiceImplTest` | unitaire (Mockito) | création, doublon, réponse de repli quand departement-service est en panne, un seul appel par code de département dans les listes |
| `DepartementServiceCallerTest` | unitaire | réponses de repli du circuit breaker : 404, service en panne, circuit ouvert, nom à `null` |
| `TeacherControllerTest` | `@WebMvcTest` | codes HTTP 201 / 400 / 404 / 503, erreurs de validation par champ |

Les tests unitaires ne démarrent ni Spring, ni base, ni Eureka : ils simulent les dépendances avec Mockito et s'exécutent en quelques millisecondes. Les tests `@WebMvcTest` et `@DataJpaTest` ne démarrent qu'une partie de Spring (la couche web, ou JPA). Tous sont lancés par la CI à chaque push.

---

## Intégration continue (GitHub Actions)

Le fichier `.github/workflows/ci.yml` est lancé par GitHub à chaque push sur `main`, à chaque pull request, ou à la main (onglet **Actions** → **CI** → **Run workflow**). Résultats : onglet **Actions** du dépôt.

| Job | Ce qu'il fait |
|---|---|
| **build** (×5, en parallèle) | pour chaque service : Java 21, puis `./mvnw -B verify` (compilation, tests, jar). Si un test échoue, les rapports sont téléchargeables dans le résumé de l'exécution |
| **docker** | si les 5 builds passent : construit les 5 images, lance tout avec `docker compose up`, puis teste de bout en bout (Config Server, Eureka, passerelle, OpenFeign, validation, tolérance aux pannes) |

### Principe

GitHub Actions lit automatiquement tous les fichiers `.yml` du dossier `.github/workflows/`. Chacun est un **workflow** : une suite de tâches que GitHub exécute sur ses propres machines. Il n'y a rien à installer ni à configurer sur GitHub : il suffit que le fichier soit poussé.

```
workflow (ci.yml)
 └── jobs  : tâches indépendantes, chacune sur sa propre machine
      └── steps : étapes exécutées dans l'ordre, sur la même machine
```

### Le fichier, partie par partie

**Nom et déclencheurs**

```yaml
name: CI

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]
  workflow_dispatch:
```

- `name` : le nom affiché dans l'onglet Actions.
- `on` : **quand** le workflow se lance :
  - à chaque `git push` sur `main` ;
  - à chaque pull request vers `main`, pour tester une branche avant de la fusionner ;
  - à la main avec `workflow_dispatch`, grâce au bouton **Run workflow**.

**Job `build` et machine utilisée**

```yaml
jobs:
  build:
    name: Build & tests (${{ matrix.module }})
    runs-on: ubuntu-latest
```

- `runs-on: ubuntu-latest` : GitHub démarre une **machine virtuelle Ubuntu neuve et vide**, détruite à la fin. La CI repart de zéro à chaque fois, sans rien de la machine du développeur : c'est ce qui la rend fiable.
- `${{ ... }}` est la syntaxe des **variables** de GitHub Actions.

**La matrice : un job par service**

```yaml
    strategy:
      fail-fast: false
      matrix:
        module:
          - configserver
          - eurekaserver
          - departement-service
          - teacher-service
          - getewayserver
```

Le projet compte **5 projets Maven indépendants**, chacun avec son `pom.xml` et son `mvnw`, sans `pom.xml` parent qui les regroupe. Il faut donc les construire un par un.

- Au lieu d'écrire 5 fois le même job, la **matrice** demande à GitHub de lancer ce job 5 fois, une fois pour chaque valeur de `module`.
- Les 5 jobs tournent **en parallèle**, sur 5 machines. Dans chacun, `${{ matrix.module }}` vaut le nom du service. C'est pour cela que l'onglet Actions affiche 5 lignes *Build & tests (...)*.
- `fail-fast: false` : si un service échoue, les 4 autres continuent. Sans cette ligne, GitHub annulerait les autres, et on ne saurait pas s'ils passent.

**Le dossier de travail**

```yaml
    defaults:
      run:
        working-directory: ${{ matrix.module }}
```

C'est l'équivalent d'un `cd <service>` avant chaque commande : `./mvnw` s'exécute dans le bon dossier.

**Étape 1 : récupérer le code**

```yaml
      - name: Récupérer le code
        uses: actions/checkout@v5
```

- La machine est vide au départ : cette étape fait un `git clone` du dépôt, à la version du commit poussé.
- `uses:` utilise une **action toute faite**, publiée par GitHub (ici `actions/checkout`, en version 5). C'est comme une bibliothèque : on n'écrit pas le code soi-même.

**Étape 2 : installer Java**

```yaml
      - name: Installer Java 21
        uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
          cache-dependency-path: ${{ matrix.module }}/pom.xml
```

- `with:` passe des paramètres à l'action : Java 21, dans la distribution Temurin (la même que dans les `Dockerfile`).
- `cache: maven` garde le dossier `~/.m2` (les dépendances téléchargées) d'une exécution à l'autre. Sans lui, chaque exécution retéléchargerait Spring Boot, Spring Cloud, etc. Avec, les exécutions suivantes vont beaucoup plus vite.
- `cache-dependency-path` lie le cache au `pom.xml` du service : s'il change (nouvelle dépendance), le cache est reconstruit.

**Étape 3 : compiler et tester**

```yaml
      - name: Compiler, tester et empaqueter
        run: ./mvnw -B verify
```

- `run:` exécute une **commande shell**, comme dans un terminal.
- `verify` est une phase Maven qui enchaîne **compile → test → package**. Si un seul test échoue, la commande s'arrête avec une erreur et le job devient rouge ❌.
- `-B` (*batch mode*) donne des logs propres, sans barres de progression, plus lisibles dans GitHub.

> Les scripts `mvnw` doivent être **exécutables** pour la machine Linux. Sinon, `./mvnw` échoue avec « Permission denied » (Windows ne fait pas cette différence). Si un nouveau service est ajouté depuis Windows : `git update-index --chmod=+x <service>/mvnw`.

**Étape 4 : rapports de tests, seulement en cas d'échec**

```yaml
      - name: Rapports de tests (en cas d'échec)
        if: failure()
        uses: actions/upload-artifact@v5
        with:
          name: rapports-tests-${{ matrix.module }}
          path: ${{ matrix.module }}/target/surefire-reports/
```

- `if: failure()` : cette étape ne s'exécute **que si une étape précédente a échoué**.
- Elle envoie alors les rapports de tests (`target/surefire-reports/`) sous forme d'**artifact** : un fichier zip téléchargeable en bas de la page de l'exécution. La machine étant détruite à la fin, c'est le seul moyen de récupérer ces rapports.

**Job `docker` : test de bout en bout avec Docker Compose**

Ce job lance **toute l'architecture** dans Docker, sur la machine de GitHub, puis l'appelle comme un vrai client. Les machines Ubuntu de GitHub ont **Docker déjà installé** : cela teste les `Dockerfile` et `docker-compose.yml` même quand Docker ne peut pas tourner sur la machine de développement.

```yaml
  docker:
    name: Docker Compose (test de bout en bout)
    runs-on: ubuntu-latest
    needs: build
    timeout-minutes: 20
```

- `needs: build` : ce job **attend que les 5 jobs `build` réussissent**. Si un seul échoue, il ne démarre pas : inutile de lancer un code cassé. Sans `needs`, tous les jobs tourneraient en même temps.
- `timeout-minutes: 20` : si un service reste bloqué, le job s'arrête au bout de 20 min (6 h par défaut).

Ses étapes, dans l'ordre :

| Étape | Commande | Rôle |
|---|---|---|
| Construire les images | `docker compose build` | construit les 5 images avec les `Dockerfile` |
| Lancer l'architecture | `docker compose up -d --wait --wait-timeout 300` | `-d` : en arrière-plan ; `--wait` : attend que les conteneurs soient démarrés, et *healthy* pour ceux qui ont un healthcheck (5 min au plus) |
| Attendre l'enregistrement dans Eureka | boucle de `curl` toutes les 5 s | un conteneur démarré n'est pas encore utilisable : il doit s'enregistrer dans Eureka, puis la passerelle et teacher-service doivent relire le registre. On attend les **3 instances** de departement-service, les **2 instances** de teacher-service et une réponse 200 de `/api/teachers/1/departement` via la passerelle |
| Tester les services | fonction `check` (voir ci-dessous) | appels de bout en bout, comme un vrai client |
| Tester la répartition de charge | 30 appels via la passerelle, puis métrique Actuator `http.server.requests` de chaque instance | **chaque instance** de departement-service (3) et de teacher-service (2) doit avoir reçu une partie des appels |
| Tester le refresh à chaud | `POST :8888/actuator/busenv`, puis `POST :8888/actuator/busrefresh` | **un seul appel** sur le Config Server : le message traverse RabbitMQ et les **5 instances** doivent l'appliquer |
| Tester Config Monitor | `POST :8888/monitor` signé avec `openssl` (HMAC-SHA256), comme GitHub | refresh **ciblé** : seules les instances de teacher-service se rechargent ; mauvaise signature → 403 |
| Tester la tolérance aux pannes | `docker compose stop departement-service-2 teacher-service-2`, puis 20 appels | grâce au retry du load balancer, les **20 appels doivent réussir** malgré les instances arrêtées |
| Logs des conteneurs | `docker compose logs` (si `failure()`) | en cas d'échec, les logs des 11 conteneurs s'affichent dans l'exécution |
| Tout arrêter | `docker compose down` (si `always()`) | toujours exécutée, même après un échec |

La fonction `check` appelle une URL avec `curl` et vérifie **le code HTTP et un texte attendu** dans la réponse. Sinon, elle affiche la réponse et fait échouer le job :

```bash
# check <méthode> <url> <code HTTP attendu> <texte attendu> [corps JSON]
check GET  http://localhost:8080/api/teachers/1/departement 200 "Informatique"
check POST http://localhost:8080/api/departements           400 "errors" '{}'
```

| Ce qui est vérifié | Appel | Attendu |
|---|---|---|
| Config Server | `GET :8888/teacher-service/default` | 200 |
| Eureka | `GET :8761/eureka/apps` | les 3 clients enregistrés (DEPARTEMENT-SERVICE, TEACHER-SERVICE, GETEWAYSERVER) |
| Passerelle → departement-service | `GET :8080/api/departements` et `/code/XYZ` | 200 avec `INFO`, puis 404 |
| Passerelle → teacher-service → departement-service (OpenFeign) | `GET :8080/api/teachers/1/departement` | 200 avec `Informatique` |
| Validation des DTO | `POST :8080/api/departements` avec `{}` | 400 avec `errors` |
| Configuration du Config Server | `GET :8080/api/teachers/author` | 200 |
| Données dans MySQL | `docker compose exec mysql mysql ...` | `INFO` dans `departement_db`, `Dupont` dans `teacher_db` |
| Base partagée par les instances | `POST` CHIM via la passerelle, puis `GET :8082`, `:8084` et `:8085` ; `GET :8083` et `:8086` pour teacher-service | 201, puis 200 sur chaque instance |
| Répartition de charge | 30 × `GET :8080/api/departements`, puis 30 × `GET :8080/api/teachers` | chaque instance a reçu au moins une requête |
| Refresh à chaud (Spring Cloud Bus) | `POST :8888/actuator/busenv` (author.name = `Bus CI`), puis `POST :8888/actuator/busrefresh` | les 5 instances renvoient `Bus CI` sur `/author`, et chacune écrit « Received remote refresh request » dans ses logs |
| Config Monitor | `POST :8888/monitor` (webhook GitHub simulé : `teacher-service.yaml` modifié), mauvaise signature puis bonne signature | 403, puis 200 : les 2 instances de teacher-service se rechargent, les 3 de departement-service non |
| Tolérance aux pannes | 20 × `GET :8080/api/teachers/1/departement` après l'arrêt d'une instance de chaque service | 0 erreur |

### Ce qui se passe après un `git push`

```
git push
   │
   ▼
GitHub voit .github/workflows/ci.yml + "on: push, main" → lance le workflow
   │
   ├─ machine 1 : configserver         ─┐
   ├─ machine 2 : eurekaserver          │  en parallèle :
   ├─ machine 3 : departement-service   ├─ checkout → Java 21 → ./mvnw verify
   ├─ machine 4 : teacher-service       │
   └─ machine 5 : getewayserver        ─┘
   │
   │  les 5 ✅ ?
   ▼
machine 6 : docker → checkout → docker compose build → up → tests de bout en bout → down
   │
   ▼
résultat global ✅ ou ❌ → affiché dans Actions, sur le commit et dans le badge du README
```

### Le badge

```markdown
[![CI](https://github.com/romaricawesso/school-spring-cloud/actions/workflows/ci.yml/badge.svg)](https://github.com/romaricawesso/school-spring-cloud/actions/workflows/ci.yml)
```

GitHub fournit automatiquement une image à l'adresse `.../workflows/ci.yml/badge.svg`. Elle est verte si la dernière exécution sur `main` a réussi, rouge sinon. Il n'y a rien d'autre à configurer.

### Suivre une exécution

1. Onglet **Actions** du dépôt → cliquer sur l'exécution (elle porte le message du commit).
2. Cliquer sur un job, par exemple *Build & tests (departement-service)*, puis sur une étape pour voir ses logs. Exemple : `Tests run: 19, Failures: 0, Errors: 0`.
3. Si un job est rouge ❌ : ouvrir l'étape en échec pour lire l'erreur. Les rapports de tests sont dans la section **Artifacts**, en bas de la page.

---

## Prochaines étapes

- [x] Eureka Server (découverte des services)
- [x] API Gateway (point d'entrée unique)
- [x] Tolérance aux pannes (retry + délais Eureka réduits)
- [x] Config Server (configuration centralisée dans le dépôt GitHub config-repo, profils qa / prod)
- [x] Circuit breaker (Resilience4j) avec réponse de repli
- [x] Docker : `Dockerfile` par service + `docker-compose.yml`, testés de bout en bout par la CI
- [x] MySQL dans Docker (profil `mysql`, base partagée par les instances, données persistantes)
- [x] Load balancing et scalabilité : 3 instances de departement-service, 2 de teacher-service, répartition vérifiée par la CI
- [x] Refresh à chaud de la configuration avec Spring Cloud Bus + RabbitMQ (`/actuator/busrefresh`), vérifié par la CI
- [x] Config Monitor : webhook GitHub signé (HMAC-SHA256) vers `/monitor`, refresh ciblé des seuls services modifiés, vérifié par la CI
- [x] Validation des DTO (`@NotBlank`, `@Size`, `@Pattern`, `@Valid`), erreurs 400 détaillées par champ
- [x] Intégration continue avec GitHub Actions (build, tests, images Docker)
- [x] Tests unitaires (services, controllers, repository, circuit breaker) : 41 tests
