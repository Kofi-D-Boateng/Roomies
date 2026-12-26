## Project Overview
The following application is an API which is scoped to the following functionality
- CRUD operations on various user profiles.
- Finding available roommates.
- Matching agreements between people who are looking to be roommates.

## Architecture
The API will integrate within our expected infrastructure listed below.
- Mongo Database: Main database which will have various collections across different services
- Redis Cache: Caching infra which will sit in front of our database and act as the materialized view.
- Kafka: Message broker of choice which will act as the bridge between what we update in redis and the actual state of a profile backed in Mongo. 

The idea is that our API will perform updates on our cached view of the profile while we send state changes via Kafka to separate services to perform the updates in sequential ordering on the main document within Mongo. This will allow us to due higher transactional batching commits while not blocking our throughput.