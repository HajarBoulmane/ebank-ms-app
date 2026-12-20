# eBank : Microservices, Agent IA et demande de crédit sécurisée

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-Spring_Cloud-6DB33F?logo=springboot&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring_AI-MCP-6DB33F?logo=spring&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-21-DD0031?logo=angular&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache_Kafka-KRaft-231F20?logo=apachekafka&logoColor=white)
![Keycloak](https://img.shields.io/badge/Keycloak-OIDC-4D4D4D?logo=keycloak&logoColor=white)

Application bancaire en **architecture microservices** avec un **agent IA** (Spring AI, MCP) et une interface **Angular**.
Ce dépôt complète l'application avec un **parcours sécurisé de demande de crédit** : dépôt par le client (depuis Angular **ou** depuis le chatbot Telegram via MCP), décision du conseiller, événements Kafka, notifications et tableau de bord.

## Conformité au sujet

| Exigence du sujet | Réalisation |
|---|---|
| Microservice de demandes de crédit (base propre, référence, statut « En attente ») | `credit-service` (H2 propre), référence `CR-AAAA-XXXXXXXX` |
| Décision du conseiller (accepter / refuser avec motif), décision conservée | `PUT /api/credits/{ref}/decision`, motif obligatoire, 2e décision refusée (409) |
| Dépôt par formulaire Angular avec confirmation | Page *Mes crédits* : saisie, récapitulatif, confirmation |
| Dépôt par chatbot Telegram via un outil MCP avec confirmation explicite | `/credit` puis bouton **Confirmer** ; outil MCP `submitCreditRequest` |
| Compte Telegram lié à l'identité E-Bank depuis une session Angular authentifiée | Code à usage unique généré dans Angular, `/link CODE` |
| Échange Telegram interrompu : rien n'est créé | Brouillon en mémoire uniquement, créé seulement après confirmation |
| Tableau de bord conseiller (en attente / acceptées / refusées, délai moyen, période, deux canaux) | `GET /api/dashboard` + page *Tableau de bord* |
| Événements Kafka (création + décision, après commit, clé = référence) | Topics `credit.created` et `credit.decided`, publication `afterCommit` |
| `notification-service` (id d'événement unique, idempotent, lecture dans Angular) | `eventId` UUID, `UNIQUE(eventId)`, page *Notifications* |
| Sécurité Keycloak / OIDC / OAuth 2.0 (Client, Advisor, droits côté serveur) | Resource servers JWT, rôles `CLIENT`, `ADVISOR`, `BOT` |
| Une extension | Suivi des demandes via Telegram (outils MCP `listMyCreditRequests`, `getCreditRequestStatus`) |
| Données fictives, README, schéma d'architecture | Comptes de démonstration, ce README, `docs/architecture.png` |

## Sommaire

1. [Architecture](#architecture)
2. [Parcours de demande de crédit](#parcours-de-demande-de-crédit)
3. [Sécurité et droits](#sécurité-et-droits)
4. [Kafka : configuration et événements](#kafka--configuration-et-événements)
5. [Lancer le projet](#lancer-le-projet)
6. [Comptes de démonstration](#comptes-de-démonstration)
7. [Scénarios à tester](#scénarios-à-tester)
8. [Extension choisie : suivi des demandes via Telegram](#extension-choisie--suivi-des-demandes-via-telegram)
9. [Captures d'écran](#captures-décran)
10. [Endpoints](#endpoints)

## Aperçu de l'application de base

<table>
  <tr>
    <td width="50%"><b>Comptes bancaires</b><br><img src="images/accounts.png" alt="Page des comptes"></td>
    <td width="50%"><b>Interface du bot (Angular)</b><br><img src="images/bot-interface.png" alt="Interface du chat dans Angular"></td>
  </tr>
</table>

## Architecture

![Schéma d'architecture](docs/architecture.png)

Le schéma montre les **deux parcours de dépôt** (A : Angular, B : Telegram), le rôle de **Keycloak** (connexion OIDC des utilisateurs, compte de service du bot, validation des JWT), l'**appel MCP** du bot vers `credit-service` et les **échanges Kafka**. Source modifiable : [`docs/architecture.mmd`](docs/architecture.mmd).

| Service | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Registre Eureka |
| `gateway-service` | 9999 | Point d'entrée unique, routage dynamique, CORS |
| `customer-service` | 8056 | Gestion des clients, serveur MCP |
| `ebank-service` | 8057 | Gestion des comptes, serveur MCP, appelle `customer-service` (OpenFeign) |
| `credit-service` | 8059 | **Demandes de crédit** : API REST, serveur MCP, base H2 propre, publie sur Kafka |
| `notification-service` | 8060 | **Notifications** : consomme `credit.decided`, base H2 propre, idempotent |
| `ebank-bot` | 8058 | Agent IA (Spring AI), client MCP, connecteurs Telegram et Discord |
| `angular-front` | 4200 | Interface web : espace client, espace conseiller, comptes, chat |
| Keycloak | 8080 | Authentification OIDC et OAuth 2.0 (realm `ebank`) |
| Kafka | 9092 | Bus d'événements (KRaft, un seul nœud) |

## Parcours de demande de crédit

**A. Depuis Angular** : le client connecté ouvre *Mes crédits*, saisit montant et durée, vérifie le récapitulatif, confirme et reçoit la référence (`CR-2026-XXXXXXXX`, statut « En attente »).

**B. Depuis Telegram via MCP** :
1. Dans Angular (session authentifiée), page *Telegram* : le client génère un **code à usage unique** (8 caractères, valable 10 minutes, lié à son identité Keycloak).
2. Dans Telegram : `/link CODE`. Le bot confirme auprès de `credit-service` avec son compte de service ; le serveur lie `chatId` et client. L'identité ne transite jamais par Telegram ni par le LLM.
3. `/credit` : le bot demande le montant, la durée, affiche le **récapitulatif** avec les boutons **Confirmer / Annuler**.
4. **Seulement après le clic sur « Confirmer »**, le code du bot appelle l'**outil MCP `submitCreditRequest`** de `credit-service` (avec le `chatId` fourni par Telegram), puis renvoie la référence au client.
5. Un échange interrompu avant confirmation (`/cancel`, abandon, expiration après 10 minutes) **ne crée aucune demande** : le brouillon vit uniquement en mémoire dans le bot. Un double clic ne crée pas de doublon.

Le LLM n'a **pas accès** aux outils de crédit (ils sont filtrés de l'agent) : il ne peut pas déposer une demande de lui-même.

Les deux canaux passent par le **même service** (`CreditService.submit`) : mêmes validations, même référence, même événement Kafka, même tableau de bord. Le client est toujours rattaché à l'identité vérifiée (JWT pour Angular, association Telegram pour le bot). Toute demande apparaît dans son espace Angular, avec son canal d'origine.

**Conseiller** : liste de toutes les demandes (filtre par statut), décision **Accepter / Refuser avec motif obligatoire**. Une demande traitée **conserve sa décision** (une 2e décision renvoie HTTP 409). Le **tableau de bord** affiche les demandes en attente, acceptées, refusées, le délai moyen dépôt → décision et la répartition par canal, avec un filtre sur la période de dépôt.

## Sécurité et droits

Connexion Angular avec **Keycloak** (OpenID Connect, code + PKCE). Les API sont des **resource servers OAuth 2.0** (Spring Security, JWT) : les droits sont appliqués **côté serveur**, pas seulement dans l'interface.

| Action | CLIENT | ADVISOR | BOT (compte de service) |
|---|---|---|---|
| Déposer une demande (`POST /api/credits`) | oui | non (403) | non |
| Lire ses propres demandes | oui | n/a | non |
| Lire la demande d'un autre client | non (403) | oui | non |
| Décider (`PUT /api/credits/{ref}/decision`) | non (403) | oui | non |
| Tableau de bord (`/api/dashboard`) | non (403) | oui | non |
| Notifications (`/api/notifications`) | oui (les siennes) | non (403) | non |
| Générer / supprimer le lien Telegram | oui | non | non |
| Confirmer un lien, appeler l'outil MCP (`/mcp`) | non | non | oui |

L'identité vient toujours du token (`preferred_username`) : le `customerId` envoyé dans un body est ignoré.

## Kafka : configuration et événements

Kafka tourne en **KRaft** (sans ZooKeeper), un seul nœud, défini dans [`docker-compose.yml`](docker-compose.yml) (conteneur `ebank-kafka`, port `9092`, tas limité à 512 Mo).

| Élément | Valeur |
|---|---|
| Topics | `credit.created` et `credit.decided` (3 partitions, 1 réplique, créés au démarrage de `credit-service`) |
| Clé Kafka | la **référence** de la demande (toutes les étapes d'une demande sont ordonnées sur la même partition) |
| Publication | **après le commit en base** (`afterCommit`) : si Kafka est arrêté, la demande reste enregistrée |
| Événement | enveloppe JSON `CreditEvent` : `eventId` (UUID unique), `eventType` (`CreditCreated` / `CreditDecided`), horodatage, référence, données de la demande |
| Consommateur | `notification-service`, groupe `notification-service`, `auto-offset-reset=earliest` (rattrape ce qu'il a manqué) |
| Idempotence | vérification `existsByEventId` **et** contrainte `UNIQUE(eventId)` en base : un événement reçu plusieurs fois ne crée qu'une notification |
| Persistance | base H2 en **fichier** (`notification-service/data/`) pour survivre au redémarrage du service |

Commandes utiles :

```bash
# voir les événements (clé affichée)
docker exec -it ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic credit.created --from-beginning --property print.key=true
docker exec -it ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic credit.decided --from-beginning --property print.key=true

# rejouer les événements de décision (notification-service ARRÊTÉ)
docker exec -it ebank-kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --group notification-service \
  --topic credit.decided --reset-offsets --to-earliest --execute
```

## Lancer le projet

**Prérequis** : Java 21, Maven (ou les `mvnw` fournis), Node.js + Angular CLI, Docker, un bot Telegram.

**1. Infrastructure** (Keycloak importe le realm `ebank` automatiquement) :

```bash
docker compose up -d            # Keycloak (http://localhost:8080, admin / admin) + Kafka
```

Si Keycloak a déjà démarré avant une modification du realm, recrée-le : `docker compose rm -sf keycloak && docker compose up -d keycloak`.

**2. Variables d'environnement** (aucun secret dans le code) :

```bash
export TELEGRAM_TOKEN=...       # token du bot (@BotFather)
export GEMINI_API_KEY=...       # clé de l'agent IA (Google AI Studio)
export DISCORD_TOKEN=...        # connecteur Discord
# optionnel : EBANK_BOT_SECRET (par défaut le secret de démonstration du realm)
```

**3. Services**, chacun dans son terminal (`./mvnw spring-boot:run` dans le dossier du service), dans cet ordre :
`discovery-service`, `customer-service`, `ebank-service`, `credit-service`, `notification-service`, `gateway-service`, `ebank-bot`.

> `ebank-bot` se connecte en MCP à `customer-service` et `ebank-service` au démarrage, puis au `credit-service` (avec le token Keycloak du bot) : ils doivent être démarrés avant lui, Keycloak aussi.

**4. Frontend** :

```bash
cd angular-front/angular-front && npm install && ng serve      # http://localhost:4200
```

**5. Telegram** (une fois, dans @BotFather : `/setcommands`) :

```
start - Démarrer
link - Associer mon compte E-Bank
credit - Déposer une demande de crédit
demandes - Suivre mes demandes
statut - Statut d'une demande
cancel - Annuler la saisie en cours
```

**Mode léger** (ordinateur limité en RAM) : pour les captures d'une seule partie, ne lance que le nécessaire, avec `-Dspring-boot.run.jvmArguments="-Xmx256m"`. Exemple pour le crédit via Angular : Keycloak, `discovery-service`, `gateway-service`, `credit-service`, Angular. Pour Telegram, commente les 2 connexions MCP `customer` et `ebank` dans `ebank-bot/src/main/resources/application.properties` si tu n'as pas lancé ces deux services.

## Comptes de démonstration

Mot de passe de tous les comptes : `1234`.

| Compte | Rôle | Usage |
|---|---|---|
| `customer-1` | CLIENT | Client de la démonstration (dépose depuis Angular et Telegram) |
| `customer-2` | CLIENT | Autre client : prouve l'isolation des données |
| `advisor-1` | ADVISOR | Conseiller : décisions et tableau de bord |
| `ebank-bot` | compte de service (BOT) | Utilisé par le chatbot (secret de démonstration `ebank-bot-secret`) |

Obtenir un token en ligne de commande :

```bash
source scripts/token.sh
TOKEN=$(token customer-1)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8059/api/credits
```

## Scénarios à tester

Les vérifications d'API (droits, décision, dashboard, notification) sont automatisées par **`bash scripts/demo.sh`** : le script attend ton Entrée aux deux moments où il faut agir dans Telegram. Voici le détail et le résultat attendu.

| # | Scénario | Résultat attendu |
|---|---|---|
| 1 | `customer-1` dépose une demande depuis Angular (*Mes crédits* : montant, durée, récapitulatif, confirmer) | Référence affichée, statut « En attente », canal ANGULAR |
| 2 | `customer-1` associe Telegram (page *Telegram* : générer un code, puis `/link CODE`) | « Compte associé » dans Telegram et dans Angular (le code ne sert qu'une fois) |
| 3 | Même compte : `/credit`, montant, durée, **Confirmer** | Référence renvoyée par le bot, demande visible dans Angular avec le canal TELEGRAM |
| 4 | Le conseiller ouvre *Demandes* | Les deux demandes du même client, avec leur canal |
| 5 | Le conseiller traite celle de Telegram (motif obligatoire) | Statut mis à jour ; le tableau de bord change (en attente −1, acceptées +1, délai moyen) ; `customer-1` voit le nouveau statut |
| 6 | `customer-2` appelle `GET /api/credits/{ref de customer-1}` | **403** |
| 7 | `customer-1` appelle `/api/dashboard` ou `PUT .../decision` | **403** |
| 8 | Telegram : `/credit`, montant, durée, puis `/cancel` (ou abandon) | Aucune nouvelle demande dans Angular ni côté conseiller |
| 9 | Arrêter `notification-service`, traiter une demande, redémarrer le service | La notification apparaît dans Angular (*Notifications*), rattrapée grâce à `earliest` |
| 10 | Arrêter `notification-service`, lancer la commande `--reset-offsets` ci-dessus, le redémarrer | Aucun doublon : toujours **une seule** notification par décision (log « doublon ignoré ») |
| 11 | Arrêter `credit-service`, puis cliquer « Confirmer » dans Telegram | Message « service momentanément indisponible, rien n'a été enregistré », boutons conservés pour réessayer |

## Extension choisie : suivi des demandes via Telegram

Deux outils MCP supplémentaires sur `credit-service`, appelés par le bot avec le `chatId` fourni par Telegram :

- `listMyCreditRequests` : liste des demandes du client lié au chat (10 dernières).
- `getCreditRequestStatus` : statut, décision et motif d'une demande. La demande d'un autre client est traitée comme inexistante (aucune fuite d'information).

Commandes : `/demandes` et `/statut CR-2026-XXXXXXXX`. Ces outils sont réservés au bot (rôle BOT) et cachés au LLM.

## Captures d'écran

**Infrastructure et sécurité**

<table>
  <tr>
    <td width="50%"><b>Eureka : services enregistrés</b><br><img src="images/eureka.png" alt="Eureka"></td>
    <td width="50%"><b>Realm Keycloak <code>ebank</code></b><br><img src="images/keycloak.png" alt="Keycloak"></td>
  </tr>
</table>

**Dépôt depuis Angular (client `customer-1`)**

<table>
  <tr>
    <td width="50%"><b>Mes crédits : demandes et dépôt</b><br><img src="images/credits-customer-1.png" alt="Page Mes crédits"></td>
    <td width="50%"><b>Notification de décision (Angular)</b><br><img src="images/notif.png" alt="Notifications"></td>
  </tr>
</table>

**Telegram via MCP**

<table>
  <tr>
    <td width="33%"><b>1. Code d'association (Angular)</b><br><img src="images/telegrame-code.png" alt="Code Telegram"></td>
    <td width="33%"><b>2. <code>/link</code> : compte associé</b><br><img src="images/telegram-verif.png" alt="Association Telegram"></td>
    <td width="33%"><b>3. <code>/credit</code> : récapitulatif, confirmation, référence</b><br><img src="images/telegram-credit-add.png" alt="Dépôt Telegram"></td>
  </tr>
</table>

**Kafka**

<img src="images/kafka.png" alt="Événement Kafka" width="700">

**Agent IA (application de base)**

<img src="images/bot.png" alt="Bot" width="700">

## Points techniques

- **Résilience** : Circuit Breaker et fallback (Resilience4j) sur `ebank-service` ; Kafka indisponible n'empêche pas l'enregistrement d'une demande ; le bot informe le client si `credit-service` est indisponible sans rien créer.
- **Agent IA** : les services exposent leurs fonctionnalités comme *tools* MCP, découverts automatiquement par le bot. Mémoire de conversation incluse, réponses en streaming côté Angular.
- **Bases de données** : chaque microservice a sa propre base (H2).
- **API** : documentation Swagger UI sur chaque service (`/swagger-ui/index.html`).

## Endpoints

Via la gateway (port 9999) ; les API protégées demandent un `Authorization: Bearer <token>`.

| Méthode | Endpoint | Accès |
|---|---|---|
| GET, POST | `/CUSTOMER-SERVICE/customers`, `/EBANK-SERVICE/account` | |
| GET | `/EBANK-BOT/chat?query=...`, `/EBANK-BOT/chatStream?query=...` | |
| POST | `/CREDIT-SERVICE/api/credits` | CLIENT |
| GET | `/CREDIT-SERVICE/api/credits`, `/CREDIT-SERVICE/api/credits/{reference}` | CLIENT (les siennes), ADVISOR (toutes) |
| PUT | `/CREDIT-SERVICE/api/credits/{reference}/decision` | ADVISOR |
| GET | `/CREDIT-SERVICE/api/dashboard?from=AAAA-MM-JJ&to=AAAA-MM-JJ` | ADVISOR |
| POST, GET, DELETE | `/CREDIT-SERVICE/api/telegram/link-code`, `/api/telegram/link` | CLIENT |
| GET, PUT | `/NOTIFICATION-SERVICE/api/notifications`, `/{id}/seen` | CLIENT |

## Auteur

**Hajar Boulmane** : Génie Logiciel et Systèmes Distribués, ENSET Mohammedia
