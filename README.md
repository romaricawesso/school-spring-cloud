# school-spring-cloud

Application de gestion scolaire en **microservices** avec **Spring Boot 4** et **Spring Cloud**.

Le projet contient :

- **eurekaserver** : l'annuaire des services (Eureka). Chaque service s'y enregistre, et les autres le retrouvent par son nom
- **departement-service** gère les départements (Informatique, Mathématiques…)
- **teacher-service** gère les enseignants et récupère les informations de leur département auprès du `departement-service` via **OpenFeign**

Chaque service métier a sa propre base de données.

---

## Architecture

```
                                         ┌──────────────────────────┐
                    ┌─── s'enregistre ──►│       eurekaserver       │
                    │                    │        port 8761         │
                    │     ┌─ s'enregistre│  (annuaire des services) │
                    │     │  + demande   └──────────────────────────┘
                    │     │  l'adresse de
                    │     │  departement-service
                    │     │
                    │   ┌─┴────────────────────────┐
   Client  ─────────┼──►│     teacher-service      │
 (Postman,          │   │        port 8083         │
  navigateur)       │   │  H2 : teacher-db         │
                    │   └────────────┬─────────────┘
                    │                │ OpenFeign
                    │                │ GET /api/departements/code/{depCode}
                    │                ▼
   Client  ─────────┼──►┌──────────────────────────┐
                    └───┤   departement-service    │
                        │        port 8082         │
                        │  H2 : departement-db     │
                        └──────────────────────────┘
```

Le `teacher-service` ne connaît pas l'adresse du `departement-service` : OpenFeign la demande à Eureka à partir de son nom (`departement-service`).

Chaque service est organisé en couches :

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
| Spring Cloud 2026.0 | Eureka (serveur + clients), OpenFeign, Config client |
| Spring Data JPA | accès aux données |
| H2 | base de données en mémoire |
| Lombok | réduction du code (getters, builders…) |
| Maven | build (wrapper `mvnw` inclus dans chaque service) |

---

## Lancer le projet

**Prérequis :** Java 21. Maven n'est pas nécessaire grâce au wrapper `mvnw`.

Lancer les services **dans cet ordre** :

```bash
# Terminal 1 : l'annuaire en premier
cd eurekaserver
./mvnw spring-boot:run

# Terminal 2
cd departement-service
./mvnw spring-boot:run

# Terminal 3
cd teacher-service
./mvnw spring-boot:run
```

Sous Windows (cmd / PowerShell), utiliser `mvnw.cmd` à la place de `./mvnw`.

On peut aussi lancer `EurekaserverApplication`, `DepartementServiceApplication` puis `TeacherServiceApplication` directement depuis IntelliJ.

Le tableau de bord Eureka est sur **http://localhost:8761** : `DEPARTEMENT-SERVICE` et `TEACHER-SERVICE` doivent y apparaître.

> Juste après le démarrage, il faut parfois attendre **jusqu'à 30 secondes** que le `teacher-service` voie le `departement-service` dans Eureka. Pendant ce temps, `depName` peut valoir `null` et `/api/teachers/{id}/departement` peut répondre 503.

Au démarrage, un `CommandLineRunner` insère des données de test :

| departement-service | teacher-service |
|---|---|
| INFO – Informatique | Jean Dupont (INFO) |
| MATH – Mathematiques | Marie Curie (PHY) |
| PHY – Physique | Albert Einstein (MATH) |

> Les bases H2 sont **en mémoire** : elles sont vidées à chaque arrêt et remplies à nouveau au démarrage.

---

## Endpoints

### departement-service — `http://localhost:8082`

| Méthode | URL | Description | Code |
|---|---|---|---|
| `POST` | `/api/departements` | créer un département | 201 |
| `GET` | `/api/departements` | lister les départements | 200 |
| `GET` | `/api/departements/{id}` | trouver par id | 200 |
| `GET` | `/api/departements/code/{depCode}` | trouver par code | 200 |
| `PUT` | `/api/departements/{id}` | modifier | 200 |
| `DELETE` | `/api/departements/{id}` | supprimer | 204 |

Exemple de body pour `POST` / `PUT` :

```json
{ "depName": "Chimie", "depCode": "CHIM" }
```

### teacher-service — `http://localhost:8083`

| Méthode | URL | Description | Code |
|---|---|---|---|
| `POST` | `/api/teachers` | créer un enseignant | 201 |
| `GET` | `/api/teachers` | lister les enseignants | 200 |
| `GET` | `/api/teachers/{id}` | trouver par id | 200 |
| `GET` | `/api/teachers/lastname/{lastName}` | chercher par nom (insensible à la casse) | 200 |
| `GET` | `/api/teachers/{id}/departement` | enseignant + département complet | 200 |
| `PUT` | `/api/teachers/{id}` | modifier | 200 |
| `DELETE` | `/api/teachers/{id}` | supprimer | 204 |

Exemple de body pour `POST` / `PUT` :

```json
{ "firstName": "Paul", "lastName": "Martin", "depCode": "INFO" }
```

Exemple de réponse : le `depName` est récupéré auprès du `departement-service` via OpenFeign.

```json
{ "id": 1, "firstName": "Jean", "lastName": "Dupont", "depCode": "INFO", "depName": "Informatique" }
```

Si le département n'existe pas ou si le `departement-service` est arrêté, `depName` vaut `null`, mais la réponse est quand même renvoyée.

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
| **404** | département ou enseignant introuvable, ou URL inexistante |
| **405** | méthode HTTP non supportée (ex. `DELETE /api/teachers`) |
| **409** | code de département déjà utilisé, ou enseignant avec le même prénom et nom déjà existant |
| **503** | `GET /api/teachers/{id}/departement` alors que le `departement-service` ne répond pas |
| **500** | erreur imprévue |

---

## Consoles H2

| Service | URL | JDBC URL | User | Mot de passe |
|---|---|---|---|---|
| teacher-service | http://localhost:8083/h2-console | `jdbc:h2:mem:teacher-db` | `sa` | *(vide)* |
| departement-service | http://localhost:8082/h2-console | `jdbc:h2:mem:departement-db` | `sa` | *(vide)* |

> Avec Spring Boot 4, la console H2 nécessite la dépendance `spring-boot-h2console` (présente dans les deux services).

---

## Configuration

Chaque service a son `src/main/resources/application.yaml` :

- **Config Server** : `optional:configserver:http://localhost:8888`. Le service démarre même si le Config Server n'est pas lancé.
- **Eureka** : chaque service s'enregistre sur `http://localhost:8761/eureka`. Le `teacher-service` trouve le `departement-service` par son nom : `@FeignClient(name = "departement-service")`, sans URL en dur.
- **eurekaserver** : `register-with-eureka: false` et `fetch-registry: false` (c'est le serveur lui-même). `enable-self-preservation: false` en dev, pour que les services arrêtés disparaissent vite du tableau de bord.

---

## Prochaines étapes

- [x] Eureka Server (découverte des services)
- [ ] Config Server (configuration centralisée)
- [ ] API Gateway (point d'entrée unique)
- [ ] Validation des DTO (`@NotBlank`, `@Valid`…)
- [ ] Tests unitaires et d'intégration
