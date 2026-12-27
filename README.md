# Distributed Systems Project

Application distribuée basée sur une architecture micro-services avec Spring Boot et Spring Cloud. La première met en place les services métier (clients et comptes bancaires), le service de découverte et la gateway. La seconde ajoute un agent conversationnel basé sur Spring AI, qui exploite les fonctionnalités des micro-services via le protocole MCP et qui est accessible depuis un client REST, Telegram et Discord.

## Structure du dépôt

```
Distributed-Systems-Project
├── discovery-service    Serveur Eureka
├── customer-service     Gestion des clients
├── ebank-sevice         Gestion des comptes bancaires
├── gateway-service      Spring Cloud Gateway
├── ebank-bot            Agent IA (Spring AI) et serveur/client MCP
└── angular-front        Interface web
```

## Architecture

![Architecture globale](docs/screenshots/architecture.png)

---

# Partie 1 : Micro-services

## Discovery Service

Serveur Eureka démarré sur le port `<8761>` avec l'annotation `@EnableEurekaServer`. Tous les autres services s'y enregistrent.

```yaml
server:
  port: <8761>
eureka:
  client:
    register-with-eureka: false
    fetch-registry: false
```

![Dashboard Eureka](docs/screenshots/eureka-dashboard.png)

## Customer-Service

Service de gestion des clients (port `<8056>`), avec Spring Data JPA et une base `<H2>`.

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/customers` | Liste des clients |
| GET | `/customers/{id}` | Consultation d'un client |
| POST | `/customers` | Ajout d'un client |

![Structure de customer-service](docs/screenshots/customer-structure.png)

![Base de données de customer-service](docs/screenshots/customer-db.png)

## EBank-Service

Service de gestion des comptes bancaires (port `<8057>`). Chaque compte est rattaché à un client par `customerId`.

| Méthode | Endpoint | Description |
|---|---|---|
| GET | `/accounts` | Liste des comptes |
| GET | `/accounts/{id}` | Consultation d'un compte avec son client |
| POST | `/accounts` | Création d'un compte |

![Structure de ebank-service](docs/screenshots/ebank-structure.png)

![Base de données de ebank-service](docs/screenshots/ebank-db.png)

## Communication avec OpenFeign

EBank-Service appelle Customer-Service par son nom Eureka grâce à un client Feign déclaré sous forme d'interface.

```java
@FeignClient(name = "customer-service")
public interface CustomerRestClient {
    @GetMapping("/customers/{id}")
    Customer getCustomerById(@PathVariable Long id);
}
```

![Résultat de l'appel Feign](docs/screenshots/feign-result.png)

## Tolérance aux pannes avec Resilience4J

L'appel au service client est protégé par un circuit breaker. Lorsque Customer-Service est indisponible, une méthode de repli renvoie une réponse par défaut.

```java
    @CircuitBreaker(name = "customerService", fallbackMethod = "getDefaultCustomer")
```

Cas normal :

![Circuit breaker normal](docs/screenshots/cb-normal.png)

Customer-Service arrêté, la méthode de repli répond :

![Circuit breaker fallback](docs/screenshots/cb-fallback.png)

## Gateway

Spring Cloud Gateway sur le port `<9999>`. Elle sert de point d'entrée unique et propose deux modes de routage : statique et dynamique.

### Routage statique

Les routes sont déclarées dans application.yml. Chaque route associe un chemin à un service enregistré dans Eureka (`lb://` délègue le choix de l'instance au load balancer).

```yaml
spring:
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id : r1
              uri : http://localhost:8056
              predicates:
                - Path= /customers/**
            - id: r2
              uri: http://localhost:8057
              predicates:
                - Path= /accounts/**
```

### Routage dynamique

Avec le locator Eureka, la gateway crée automatiquement une route pour chaque service enregistré, sans déclaration manuelle. Le nom du service sert de préfixe dans l'URL.

Exemple : `http://localhost:9999/CUSTOMER-SERVICE/customers`

![Routage dynamique](docs/screenshots/gateway-dynamic.png)
## Tests des services backend

### Postman

![Postman GET](docs/screenshots/postman-get.png)

![Postman POST](docs/screenshots/postman-post.png)


### Swagger-UI

La documentation est générée avec Springdoc OpenAPI et accessible sur `/swagger-ui.html` pour chaque service.

![Swagger Customer-Service](docs/screenshots/swagger-customer.png)

![Swagger EBank-Service](docs/screenshots/swagger-ebank.png)


---

# Partie 2 : Agent IA et MCP

## Agent IA avec Spring AI

Le module `ebank-bot` contient l'agent conversationnel. Il utilise Spring AI avec le modèle `gemini-3.8-flash` et conserve l'historique de la conversation.

```yaml
spring.application.name=ebank-bot
spring.ai.google.genai.api-key=${GEMINI_API_KEY}
spring.ai.google.genai.chat.options.model=gemini-3.8-flash
spring.cloud.discovery.enabled=true
spring.cloud.config.enabled=false
server.port=8058
spring.ai.mcp.client.streamable-http.connections.customer.url=http://localhost:8056/mcp
spring.ai.mcp.client.streamable-http.connections.ebank.url=http://localhost:8057/mcp
discord.token=${DISCORD_TOKEN}
telegram.token=${TELEGRAM_TOKEN}
eureka.client.jersey.enabled=false
```

![Structure de ebank-bot](docs/screenshots/bot-structure.png)

## Exposition des micro-services via MCP

Les fonctionnalités des micro-services sont exposées comme outils MCP. Chaque méthode utile est annotée pour être découverte par le client.

```java
@Tool(description = "<description de l'outil>")
public <Type> <nomDeLaMethode>(...) { ... }
```

## Outils exposés

| Service | Outil | Rôle |
|---|---|---|
| customer-service | `getAllCustomers` | Récupérer tous les clients |
| customer-service | `findCustomerById` | Rechercher un client par son identifiant |
| customer-service | `saveCustomer` | Enregistrer un nouveau client |
| ebank-service | `getAllBankAccounts` | Récupérer tous les comptes bancaires |
| ebank-service | `getBankAccountById` | Récupérer un compte bancaire par son identifiant, avec les informations du client associé |
| ebank-service | `save` | Créer un compte bancaire en vérifiant le client associé |

![Outils MCP exposés](docs/screenshots/mcp-tools1.png)
![Outils MCP exposés](docs/screenshots/mcp-tools2.png)


## Test des services via un client MCP

Les outils sont testés avec `MCP Inspector`.

![Test avec le client MCP](docs/screenshots/mcp-client-test.png)

## Test du chatbot

### Client REST

Requête : `GET http://localhost:8058/chat?query=Donnez%20moi%20la%20liste%20des%20comptes%20sous%20forme%20du%20tableau`

![Test REST du chatbot](docs/screenshots/chatbot-rest.png)

### Telegram

Le chatbot est intégré à Telegram à l'aide de la bibliothèque TelegramBots et du mécanisme **Long Polling**. Les messages reçus sont transmis à l'agent conversationnel `EbankAIAgent`, qui génère une réponse ensuite envoyée à l'utilisateur.

Le bot prend également en charge les messages contenant des images, transmises à l'agent IA pour analyse.

![Chatbot sur Telegram](docs/screenshots/chatbot-telegram.png)

### Discord

Le chatbot est intégré à Discord à l'aide de `spring-boot-starter-discord`. Le composant `DiscordBot` traite les messages reçus, les transmet à l'agent conversationnel `EbankAIAgent` et publie les réponses dans le canal Discord.

Les messages envoyés par des bots sont ignorés afin d'éviter les boucles de réponses.

![Chatbot sur Discord](docs/screenshots/chatbot-discord.png)

---

# Partie 3 : Demandes de crédit

## Credit-Service

Microservice des demandes de crédit (port `8059`), avec sa propre base H2 sur fichier. Une demande reçoit une référence et le statut `EN_ATTENTE`. Une fois acceptée ou refusée, sa décision ne peut plus changer.

| Méthode | Endpoint | Description |
|---|---|---|
| POST | `/credits` | Déposer une demande |
| GET | `/credits/me` | Lister mes demandes |
| GET | `/credits/me/{reference}` | Consulter une de mes demandes |
| GET | `/credits` | Lister toutes les demandes (conseiller) |
| PUT | `/credits/{reference}/decision` | Accepter ou refuser avec un motif |
| GET | `/credits/stats?from=&to=` | Compteurs par statut et délai moyen de décision (conseiller) |

Règles de validation : montant entre 1 000 et 1 000 000, durée entre 6 et 360 mois, motif obligatoire (250 caractères maximum).

### Scénarios de test

Les requêtes se trouvent dans `credit-service/requests.http` et s'exécutent dans l'ordre depuis IntelliJ IDEA.

#### Dépôt d'une demande valide

La demande est créée (`201`) avec une référence et le statut `EN_ATTENTE`.

![Dépôt d'une demande](docs/screenshots/credit-depot.png)

#### Consultation de mes demandes

Le client retrouve ses propres demandes (`200`).

![Mes demandes](docs/screenshots/credit-mes-demandes.png)

#### Consultation par un autre client

L'accès à la demande d'un autre client est refusé (`403`).

![Accès interdit](docs/screenshots/credit-acces-interdit.png)

#### Décision du conseiller

La demande est acceptée avec un motif (`200`).

![Décision du conseiller](docs/screenshots/credit-decision.png)


Règles de validation : montant entre 1 000 et 1 000 000, durée entre 6 et 360 mois, motif obligatoire (250 caractères maximum).

### Sécurité (Keycloak)

Les API sont protégées par OAuth 2.0 (JWT émis par Keycloak, realm `ebank`). Les droits sont appliqués côté serveur dans `SecurityConfig`. L'identité du client provient du token (`sub`), jamais d'un paramètre de la requête.

| Rôle | Droits |
|---|---|
| `CLIENT` | Déposer une demande, consulter uniquement les siennes |
| `CONSEILLER` | Lister toutes les demandes, décider, accéder au tableau de bord |

Comptes de démonstration (mot de passe `1234`) : `client1`, `client2`, `conseiller1`.

#### Configuration de Keycloak

Démarrer Keycloak en local (`kc start-dev`, port 8080), puis importer `keycloak/ebank-realm.json` depuis la console d'administration (Create realm → Browse).

![Realm ebank](docs/screenshots/keycloak.png)

### Lancement

Démarrer Keycloak et `discovery-service`, puis :

```bash
cd credit-service
./mvnw spring-boot:run
```

### Scénarios de test

Les requêtes se trouvent dans `credit-service/requests.http` et s'exécutent dans l'ordre depuis IntelliJ IDEA.

#### Obtention d'un token

Le client s'authentifie auprès de Keycloak et reçoit un token JWT.

![Token client1](docs/screenshots/credit-token.png)

#### Dépôt d'une demande valide

La demande est créée (`201`) avec une référence et le statut `EN_ATTENTE`.

![Dépôt d'une demande](docs/screenshots/credit-depot-security.png)

#### Consultation de mes demandes

Le client retrouve ses propres demandes (`200`).

![Mes demandes](docs/screenshots/credit-mes-demandes-security.png)

#### Consultation par un autre client

L'accès à la demande d'un autre client est refusé (`403`).

![Accès interdit](docs/screenshots/credit-acces-interdit-security.png)

#### Un client n'accède pas aux fonctions du conseiller

Un client ne peut ni lister toutes les demandes ni prendre une décision (`403`).

![Rôle interdit](docs/screenshots/credit-role-interdit-security.png)

#### Le conseiller liste toutes les demandes

Le conseiller voit les demandes de tous les clients (`200`).

![Liste du conseiller](docs/screenshots/credit-liste-conseiller-security.png)

#### Décision du conseiller

La demande est acceptée avec un motif (`200`). Une seconde décision sur la même demande est refusée (`409`).

![Décision du conseiller](docs/screenshots/credit-decision-security.png)

#### Requête sans token

Sans authentification, l'API répond `401`.

![Sans token](docs/screenshots/credit-sans-token.png)

### Interface Angular (client)

Connexion via Keycloak (OpenID Connect, PKCE) puis dépôt d'une demande en deux temps : saisie, récapitulatif, confirmation explicite. La référence est affichée après le dépôt.

![Connexion Keycloak](docs/screenshots/angular-login.png)

![Formulaire de dépôt](docs/screenshots/angular-depot-form.png)

![Confirmation](docs/screenshots/angular-depot-confirm.png)

![Référence reçue](docs/screenshots/angular-depot-reference.png)

![Mes demandes](docs/screenshots/angular-mes-demandes.png)

### Interface Angular (conseiller)

Le conseiller consulte les demandes des deux canaux (Angular et Telegram), les accepte ou les refuse avec un motif, et suit les indicateurs. Le filtre de période porte sur la date de dépôt.

![Tableau de bord](docs/screenshots/angular-dashboard.png)

![Décision avec motif](docs/screenshots/angular-conseiller-decision.png)

![Tableau de bord](docs/screenshots/angular-dashboard.png)

![Statut mis à jour côté client](docs/screenshots/angular-client-statut.png)

#### Tests de l'API du tableau de bord

![Statistiques conseiller](docs/screenshots/credit-stats.png)

![Statistiques conseiller filtrées](docs/screenshots/credit-stats-filtrees.png)

![Statistiques interdites à un client](docs/screenshots/credit-stats-interdit.png)

## Événements Kafka et notifications

### Configuration de Kafka

Kafka est lancé avec Docker Compose (image `apache/kafka`, mode KRaft, un seul nœud, port 9092) :

```bash
docker compose up -d
```

Vérifier les topics (créés automatiquement par le `credit-service` au démarrage) :

```bash
docker exec ebank-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list
```

| Topic | Contenu | Clé Kafka |
|---|---|---|
| `credit.submitted` | Dépôt d'une demande (Angular ou Telegram) | référence de la demande |
| `credit.decided` | Décision du conseiller | référence de la demande |

Chaque événement est un JSON avec un `eventId` unique (UUID). Il est publié **après le commit** de la base (`@TransactionalEventListener(AFTER_COMMIT)`). Si Kafka est indisponible, la demande reste enregistrée et l'erreur est journalisée. Une amélioration possible serait un pattern *outbox*.

![Topics Kafka](docs/screenshots/kafka-topics.png)

![Événement credit.submitted](docs/screenshots/kafka-submitted.png)

![Événement credit.decided](docs/screenshots/kafka-decided.png)

### Notification-Service (port 8060)

Il consomme `credit.decided` (groupe `notification-service`) et enregistre une notification dans sa propre base. **Idempotence** : l'`eventId` est unique en base, et un événement déjà traité est ignoré. Le client consulte ses notifications dans Angular (`GET /notifications/me`).

![Notifications du client](docs/screenshots/notification-angular.png)

### Scénarios de test Kafka

| Scénario | Résultat attendu |
|---|---|
| Décision traitée | Une notification apparaît dans l'espace du client |
| Consommateur arrêté pendant la décision, puis redémarré | La notification est reçue après le redémarrage |
| Rejeu des événements (reset des offsets) | Aucun doublon de notification |

![Notification après redémarrage](docs/screenshots/notification-restart.png)

![Rejeu sans doublon](docs/screenshots/notification-replay.png)

## Dépôt de crédit via Telegram (MCP)

### Parcours

1. **Association** : le client connecté dans Angular génère un code à usage unique (10 minutes), puis envoie `/link CODE` au bot. Le `credit-service` relie alors le chat Telegram à l'identité Keycloak du client (`sub`).
2. **Dépôt** : `/credit`, montant, durée, récapitulatif, réponse `OUI` explicite. Le bot appelle alors l'outil MCP `internal_submit_credit` du `credit-service`. Le même service valide et enregistre la demande (canal `TELEGRAM`) et publie l'événement Kafka.
3. **Interruption** : tant que le client n'a pas répondu `OUI`, l'état n'existe qu'en mémoire du bot (expiration après 10 minutes). Aucun appel n'est fait, aucune demande n'est créée.

### Choix de sécurité

- La confirmation est imposée par le code du bot, pas par le prompt du LLM.
- Le `chatId` provient du message Telegram, jamais d'un paramètre choisi par le LLM.
- Les outils `internal_*` sont retirés de la liste des outils proposés au LLM.
- Le endpoint `/mcp` du `credit-service` exige l'en-tête `X-Service-Key` (variable `BOT_SERVICE_KEY`).
- Limite connue : clé partagée plutôt que client Keycloak (client credentials).

### Outils MCP du credit-service

| Outil | Rôle |
|---|---|
| `internal_link_telegram` | Associer un chat à un client avec un code |
| `internal_telegram_status` | Vérifier l'association d'un chat |
| `internal_check_credit` | Valider montant et durée sans rien enregistrer |
| `internal_submit_credit` | Enregistrer la demande après confirmation |

![Liaison Angular](docs/screenshots/telegram-link-angular.png)

![Liaison Telegram](docs/screenshots/telegram-link-chat.png)

![Dépôt Telegram](docs/screenshots/telegram-depot-chat.png)

![Demande Telegram dans Angular](docs/screenshots/telegram-depot-angular.png)

![Dépôt interrompu](docs/screenshots/telegram-interrompu.png)

## Guide de lancement

| Ordre | Composant | Port | Lancement |
|---|---|---|---|
| 1 | Keycloak | 8080 | `kc start-dev`, puis import de `keycloak/ebank-realm.json` |
| 2 | Kafka | 9092 | `docker compose up -d` |
| 3 | discovery-service | 8761 | `./mvnw spring-boot:run` |
| 4 | credit-service | 8059 | `./mvnw spring-boot:run` |
| 5 | notification-service | 8060 | `./mvnw spring-boot:run` |
| 6 | customer-service, ebank-service | 8056, 8057 | `./mvnw spring-boot:run` |
| 7 | gateway-service | 9999 | `./mvnw spring-boot:run` |
| 8 | ebank-bot | 8058 | variables d'environnement requises (jetons et clé Gemini), puis `./mvnw spring-boot:run` |
| 9 | Angular | 4200 | `npm install` puis `ng serve` |

### Comptes de démonstration (Keycloak, realm `ebank`)

| Compte | Rôle | Mot de passe |
|---|---|---|
| `client1` | CLIENT | `1234` |
| `client2` | CLIENT | `1234` |
| `conseiller1` | CONSEILLER | `1234` |

## Extension : suivi des demandes via Telegram

Un outil MCP `my_credit_requests` permet au client de consulter le statut de **ses propres** demandes depuis le chatbot, par la commande `/demandes` ou en langage naturel. Le client est identifié par la liaison chat Telegram / identité Keycloak. Le `chatId` voyage dans les métadonnées MCP (`_meta`) renseignées par le code du bot : le LLM ne peut ni le choisir ni le modifier, et l'outil ne lit que les demandes du client lié.

![Outils proposés au LLM](docs/screenshots/suivi-outils-llm.png)

![Commande /demandes](docs/screenshots/suivi-commande.png)

![Question en langage naturel](docs/screenshots/suivi-llm.png)

![Isolation entre clients](docs/screenshots/suivi-isolation.png)

## Démonstration du projet

Cette vidéo présente le fonctionnement global de la plateforme.

[Regarder la vidéo de démonstration](https://github.com/Anassbouderhem/Distributed-Systems-Project/raw/refs/heads/main/docs/demo/demo.mp4)
[Consulter les fichiers de démonstration](https://github.com/Anassbouderhem/Distributed-Systems-Project/tree/main/docs/demo)
---
