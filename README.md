# Synapse Spring Boot Example

14 API endpoints wrapping [pyrx-synapse-java](https://github.com/pyrx-tech/pyrx-synapse-java) with [Spring Boot](https://spring.io/projects/spring-boot).

## Setup

1. Ensure Java 17+ and Maven are installed
2. Copy `.env.example` to `.env` and fill in your credentials
3. Export environment variables: `export $(cat .env | xargs)`

## Run

```bash
mvn spring-boot:run
# Server starts on http://localhost:4013
```

## Endpoints

### Core
| Method | Path | Description |
|--------|------|-------------|
| POST | /api/track | Track event |
| POST | /api/track/batch | Batch track events |
| POST | /api/identify | Identify contact |
| POST | /api/identify/batch | Batch identify contacts |
| POST | /api/send | Send email |

### Contacts
| Method | Path | Description |
|--------|------|-------------|
| GET | /api/contacts | List contacts |
| GET | /api/contacts/:id | Get contact |
| PUT | /api/contacts/:externalId | Update contact |
| DELETE | /api/contacts/:externalId | Delete contact |

### Templates
| Method | Path | Description |
|--------|------|-------------|
| GET | /api/templates | List templates |
| POST | /api/templates | Create template |
| GET | /api/templates/:slug | Get template |
| PUT | /api/templates/:slug | Update template |
| DELETE | /api/templates/:slug | Delete template |
| POST | /api/templates/:slug/preview | Preview template |

## Test

```bash
export SYNAPSE_API_KEY=psk_live_...
export SYNAPSE_WORKSPACE_ID=ws_...
bash test.sh
```

- [Synapse Docs](https://synapse.pyrx.tech/developers)
- [Java SDK](https://synapse.pyrx.tech/developers/sdks/java)
