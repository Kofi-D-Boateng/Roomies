# Database migrations

## Gradle task

The repository-level `migrateDatabase` task applies pending Liquibase changesets for the selected service. Set both environment variables before running the task:

- `LIQUIBASE_CHANGELOG_FILE`: repository-relative path to the service's master changelog.
- `MONGODB_URI`: connection URI for the target MongoDB database.

```shell
./gradlew migrateDatabase
```

Keep database URIs in a secret manager; never commit them to the repository.

## GitHub Action

The composite action at `.github/actions/liquibase-migrate` runs the Gradle task with caller-provided inputs. It does not check out the repository or install Java. The calling job must already have checked out the source at the repository root and configured Java 17.

```yaml
jobs:
  migrate:
    runs-on: ubuntu-latest
    steps:
      - uses: ./.github/actions/liquibase-migrate
        with:
          changelog-file: roommates-api/src/main/resources/db/changelog/database-changelog.yml
          database-url: ${{ secrets.ROOMIES_MONGODB_URI }}

  deploy:
    needs: migrate
    # Add service-specific deployment steps here.
```

Each service supplies its own master changelog path and database URI. The deployment job must depend on the migration job so deployment cannot proceed after a failed migration. Keep pull-request build and test workflows separate from migrations against deployment databases.
