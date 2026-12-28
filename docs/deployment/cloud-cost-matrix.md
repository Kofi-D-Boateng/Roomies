# Cloud deployment cost matrix

**Price check:** 2026-12-27

**Currency and baseline:** USD; US regions; 730 hours per month. Prices are planning estimates, not quotes. Recheck the linked calculators for the chosen region and account before provisioning.

## What Roomies needs

The current application is a Java 17 / Spring Boot API. Its configured runtime dependencies are MongoDB, Redis, and Kafka. It also integrates with Google Maps and has optional IP geolocation configuration. The existing local application settings use `localhost` for the data services, so deployment requires remote connection settings and secrets supplied outside the source tree. No Dockerfile is present yet.

The cost estimate below treats the application as one container and compares its hosting separately from its data services. Data services can be provider-neutral (such as Atlas) or provider-specific; deploying on AWS, Google Cloud, or Azure does not require using every managed service from that cloud.

## Quick comparison

| Provider | API hosting option | Ongoing free allowance | Scale to zero | Practical assessment |
|---|---|---:|---|---|
| Google Cloud | Cloud Run, request-based billing | 180,000 vCPU-seconds, 360,000 GiB-seconds, and 2 million requests per billing account each month | Yes | Good fit for an intermittently used API. Connect to managed data services over the internet; account for outbound traffic and cold starts. |
| Microsoft Azure | Container Apps, Consumption plan | 180,000 vCPU-seconds, 360,000 GiB-seconds, and 2 million requests per subscription each month | Yes | Similar free allowance and scale-to-zero behavior. Use the Azure calculator for region-specific overage rates. |
| AWS | ECS on Fargate | New-account credits/free-plan offers are time-limited; no ongoing free Fargate allowance for a continuously running task | Not for a continuously running ECS service | Flexible, but not the best strict-$0 always-on host after introductory credits. Compute estimate below excludes ingress and networking. |
| Oracle Cloud Infrastructure (OCI) | Always Free Ampere A1 VM | Up to 2 OCPUs, 12 GB RAM, and 200 GB block storage in the home region | No | Can host the whole stack on one VM at no compute/storage charge within limits. More operations, no managed-service resilience, and idle instances can be reclaimed. |

Google Cloud and Azure can keep the API itself at $0 when it is idle or within the monthly free grant. They do not make a whole deployment automatically free: database/broker usage, outbound traffic, logs, DNS, and third-party APIs can still add charges.

## Component price matrix

| Component | Free-first choice | Published free allowance / rate | Cost to enter the worksheet |
|---|---|---|---|
| API container | Google Cloud Run, request-based | Monthly: 180,000 vCPU-seconds, 360,000 GiB-seconds, 2 million requests. In `us-central1`, overage rates are $0.000024/vCPU-second and $0.0000025/GiB-second. | Use the worked example below; add outbound network, registry, and logging charges. |
| API container | Azure Container Apps, Consumption | Monthly: 180,000 vCPU-seconds, 360,000 GiB-seconds, 2 million requests per subscription. Scales to zero. | Enter chosen-region rates in the Azure calculator; its public page does not expose a single region-independent overage rate. |
| API container | AWS ECS/Fargate, Linux x86 in `us-east-1` | $0.000011244/vCPU-second and $0.000001235/GB-second. No ECS orchestration fee. | `active task seconds × vCPU × rate + active task seconds × GB × rate`. Add public IPv4, ingress/load balancing, logs, storage, and data transfer. |
| API + all data services | OCI Always Free A1 VM, self-managed | 1,500 OCPU-hours and 9,000 GB-hours monthly (equivalent to 2 OCPUs and 12 GB RAM), plus 200 GB block storage. | $0 within the Always Free limits. Include the value of operating the VM, backups, and monitoring yourself; do not treat this as an HA production design. |
| MongoDB | See the MongoDB portability comparison below | Atlas Free: $0 / 512 MB. Google Firestore with MongoDB compatibility: daily free operation/storage quotas. Azure DocumentDB: 32 GB free tier. AWS DocumentDB: one-month trial. | Which option is cheapest depends on the MQL/API features the app uses, not just its connection string. |
| Redis | Upstash Redis Free | $0; 250 MB, 500,000 commands/month, and 10 GB monthly bandwidth. | $0 within limits. Overages or moving to a paid plan change the bill; check client/TLS compatibility and service-region latency. |
| Messaging | See the managed Kafka and native messaging comparison below | Varies: some Kafka services have a fixed hourly cluster/capacity charge; queue/event APIs may bill per request or data volume. | Choose based on whether Kafka's log/replay semantics are required, not just the provider name. |
| Public domain / DNS | Registrar and DNS provider | Domain registration is normally paid; DNS may have a free tier. | Enter annual domain fee divided by 12, plus any DNS, certificate, or traffic charges. A provider URL can avoid a custom domain initially. |
| External API and messaging | Google Maps, IP geolocation, email/SMS delivery | Depends on call volume, API product, and sender/provider. | `monthly calls × applicable unit price`; keep separate from cloud compute. Configure quotas/budgets for each provider. |

The Atlas Free cluster is useful for a prototype, not a production availability target. Its documented limitations include shared resources, no private endpoints, and restricted backup and cluster-management features.

## Messaging: hosted Kafka and provider-native alternatives

### Confluent Cloud is hosted; you do not operate its brokers

Confluent Cloud is a managed SaaS, similar in operating model to MongoDB Atlas: Confluent operates the Kafka brokers. In the Confluent web console, create an environment, choose **Add cluster**, select a cluster type and an underlying cloud/region, review the estimate, and launch. Then create topics and a scoped service-account API key. The console provides the bootstrap endpoint and client configuration. No VM, broker installation, or Kafka patching is yours to manage.

There is still a small amount of setup: choosing cloud/region and cluster type, setting up topics and permissions, storing the API secret, and wiring the app's networking and client properties. Confluent's quick start says provisioning takes a few minutes. The Basic tier lists its first eCKU as free, but data ingress/egress and retained storage are separately priced; the Standard tier starts at about $385/month on Confluent's pricing page. Introductory credits are temporary.

### Managed Kafka choices

| Provider/service | What is managed / Kafka compatibility | Published price signal | Fit and caveats |
|---|---|---|---|
| Confluent Cloud Basic | Fully hosted by Confluent; choose AWS, Google Cloud, or Azure as the underlying cloud and a region. Kafka Java client remains in use. | First eCKU free; $0.05/GB ingress and egress; $0.08/GB-month storage. Standard starts at about $385/month. | Easiest hosted way to keep Kafka without operating brokers, and not tied to one cloud provider. Cross-cloud placement can add latency and egress. |
| AWS MSK Serverless | AWS operates a Kafka-compatible service and scales capacity; clients still use Kafka APIs. | US East (Ohio) example rates: $0.75/cluster-hour, $0.0015/partition-hour, $0.10/GB written, $0.05/GB read, and $0.10/GB-month storage. No ongoing free allowance shown; new-account credits may offset trial usage. | With the app's nine topic declarations and three partitions each (27 partitions), the 730-hour baseline is about **$577.07/month** for cluster and partition hours alone. Add data, storage, and networking. The existing topic declarations request replication factor 1; confirm topic provisioning and managed replication requirements before deployment. |
| Google Cloud Managed Service for Apache Kafka | Google operates Apache Kafka; a minimum of 3 cluster vCPUs is required. | `us-central1`: $0.09/DCU-hour; local storage $0.000232877/GiB-hour; inter-zone transfer $0.01/GiB. A 3-vCPU / 12-GiB example with default 100-GiB-per-vCPU local storage is about **$248/month** for compute and local disk at 730 hours, before traffic and other storage. Google's 10-MiB/s producer example is about $1,100/month. No free tier shown. | Kafka-compatible, but a poor match for an idle/zero-budget deployment because cluster capacity remains provisioned and the minimum is substantial. |
| Azure Event Hubs for Kafka | No Kafka brokers to create or manage. Event Hubs exposes a Kafka endpoint; the Kafka protocol is supported on Standard, Premium, and Dedicated tiers, not Basic. | Standard is billed per Throughput Unit-hour plus ingress events; one TU provides up to 1 MB/s ingress, 2 MB/s egress, and 84 GB retention. The public page requires region selection for prices; no ongoing free grant is listed there. | Can often keep the Kafka client and change endpoint/auth settings. It is not full Kafka: supported features and tier limits differ. The app must use compatible topic/partition provisioning and retry behavior. |
| OCI Streaming with Kafka APIs | Oracle operates a streaming service; producer, consumer, admin, and group APIs are supported, but not every Kafka feature. | Pay-as-you-use for throughput and storage; use the OCI estimator for the selected region and stream settings. No always-free Streaming allowance is listed on the Always Free resources page. | Kafka API access avoids operating a cluster. It does not support Kafka Streams, transactions, compaction, idempotent production, or dynamic partition addition. SASL/PLAIN auth tokens and OCI IAM are provider-specific. |

The AWS estimate uses the application's current nine topic declarations only as a partition-count example. Managed services often control replication and topic settings; do not assume that `NewTopic` declarations with replication factor 1 work unchanged. Provision topics explicitly or test the exact admin calls and topic settings against the selected service.

### Native cloud messaging (not Kafka-compatible)

If these events are work items or notifications rather than replayable streams, a provider-native queue or pub/sub service may be cheaper and simpler than running Kafka. These services require a different client/API and changes to producers and consumers; they are not drop-in Kafka endpoints.

| Provider/service | Price signal | Semantics and migration work |
|---|---|---|
| AWS SQS (FIFO where per-key ordering is needed; SNS can fan out) | 1 million SQS requests per month free for all customers; pay per request beyond that. A send, receive, and delete each count as requests. | FIFO preserves order within a message group. Replace the Kafka adapter and update every consumer; model each consumer/fan-out path as a queue or SNS subscription. |
| Google Cloud Pub/Sub | First 10 GiB of message-delivery throughput per billing account each month free, then $40/TiB. Retained messages and cross-region/network traffic can add cost. | Native topic/subscription model with optional ordering keys. Implement a Pub/Sub adapter and migrate consumers; semantics, acknowledgments, retries, and replay differ from Kafka. |
| Azure Service Bus Standard | First 13 million operations/month are included, but Standard has a fixed hourly base charge; exact price depends on region. Basic does not offer topics or sessions. | Standard supports topics, subscriptions, transactions, and sessions (use sessions for ordered processing). Use the Service Bus SDK and update consumers; this is separate from Event Hubs' Kafka endpoint. |

**Practical choice:** If keeping Kafka is a firm requirement, Azure Event Hubs or OCI Streaming avoid broker operations and are worth a compatibility spike; AWS MSK Serverless and Google Managed Kafka have clear always-on cost floors. If the events only need queue/pub-sub behavior, SQS FIFO, Pub/Sub, and Service Bus are credible cloud-native options, but changing them is an application and consumer migration—not just a deployment setting. Confluent remains a valid managed Kafka option even if it is not the preferred long-term provider-specific deployment.

### How much change the current app needs

The code already has a `MessageBroker` interface, but its only implementation is `KafkaMessageBrokerService` using Spring Kafka. This gives a seam for adding adapters; it does not make a non-Kafka transport interchangeable yet. Kafka-compatible offerings can usually retain `KafkaTemplate`, but still need their own bootstrap address, TLS/SASL or IAM authentication, secrets, networking, and supported-topic settings. Confluent requires TLS 1.2 and SASL authentication; the current producer configuration only sets the bootstrap server and serializers.

For any hosted broker, keep credentials outside `application.yml`. Confirm that all nine configured topics can be created with the chosen service's permissions and replication policy. The downstream consumers are not in this repository; their authentication, retry, acknowledgment, ordering, and dead-letter behavior must be migrated and tested too. A non-Kafka native service needs producer and consumer adapters, not only a new URL.

## MongoDB portability: cloud-hosted does not mean identical

| Provider/service | MongoDB API and pricing/free offer | What to verify for Roomies |
|---|---|---|
| MongoDB Atlas | The actual MongoDB service, hosted on AWS, Google Cloud, or Azure regions. Free tier is $0 with 512 MB shared storage/resources. | Most portable choice across these clouds while retaining MongoDB and Atlas features. Atlas Free has shared resources, restricted backups, and no private endpoints; the free cluster is not a production availability target. Moving the cluster to another provider still requires a data migration and connection/network changes. |
| AWS DocumentDB | AWS-managed MongoDB-compatible service. One-month trial includes 750 hours/month of `db.t3.medium`, 30 million I/Os, 5 GB storage, and 5 GB backup storage; paid rates apply afterward. | AWS lists API compatibility for MongoDB 3.6, 4.0, 5.0, and 8.0, with documented functional differences. Test the app's Mongo commands, indexes, Liquibase changes, and search behavior before migration. |
| Google Firestore with MongoDB compatibility | GA Firestore Enterprise edition with a MongoDB-compatible API; serverless/pay-per-use, not the MongoDB server. Free tier applies to one database per project: 1 GiB stored, 50,000 read units/day, 40,000 write units/day, 10 GiB outbound/month, plus listed event/update quotas. Paid usage starts at $0.05/million read units, $0.26/million write units, and $0.24/GiB-month storage; full-text/geospatial scans can add read units. | A real first-party GCP option. It supports a growing subset of the API, but the engine and billing model differ from MongoDB. Full-text/geospatial query behavior, Liquibase operations, and index definitions must be tested against the current compatibility docs. |
| Azure DocumentDB (with MongoDB compatibility) | Azure-managed open-source DocumentDB engine, not MongoDB server. Free tier: 32 GB, lifetime of account, one cluster per subscription in a limited set of regions; free tier pauses after 60 days' inactivity and lacks HA and backup/restore. Paid clusters are billed by vCore and storage. | Microsoft reports 99.03% MongoDB operator compatibility and built-in text/geospatial search, but that does not prove equivalence to Atlas Search. Test the app's exact aggregation/search stage and Liquibase/index operations. |

There are two distinct Azure products with similar names: Azure DocumentDB (vCore-based, described above) and the older Azure Cosmos DB API for MongoDB (RU-based). Do not use the products' compatibility or pricing claims interchangeably.

For this codebase, the main portability trap is search. The default `MVP1` path emits an Atlas `$search` aggregation stage and expects an Atlas Search index. A compatible wire protocol or MongoDB driver does not guarantee that Atlas-specific index/query behavior will work unchanged. `MVP2` uses `$geoNear`, which is more conventional MongoDB aggregation syntax, but must also be tested on each alternative. Atlas is the safest choice if avoiding a database migration or search rewrite is more important than using a cloud provider's first-party database.

## Confluent Cloud setup in practice

1. Sign in at [Confluent Cloud](https://confluent.cloud), create an environment, and add a Basic cluster. Select the underlying cloud and region (ideally the same cloud/region as the API), review the estimate, and launch.
2. Create the required topics and a dedicated service account/API key with only the required cluster/topic permissions. Copy the cluster bootstrap endpoint and client configuration from the console.
3. Store the API key secret in the deployment platform's secret store. Configure Spring Kafka with the bootstrap endpoint, TLS, and the required SASL mechanism/credentials; do not paste credentials into source or commit them.
4. Verify topic creation, partitions, replication behavior, and producer delivery from the deployed API. A portal-created managed cluster removes broker installation and maintenance, not the need to configure the application or its consumers.

This is similar to Atlas in that the vendor hosts the data service and provides a console/endpoint. The difference is that a Kafka deployment still has logical Kafka resources—environment, cluster, topics, service identities, and client configuration. You are not managing the servers underneath those resources.

## Worked monthly API estimate

This is a deliberately small, single-instance planning baseline, not a sizing recommendation:

- Linux container: **0.5 vCPU and 1 GiB RAM**
- **730 active hours/month** (an always-active comparison; scale-to-zero services may use much less)
- **2 million requests/month or fewer**
- No extra storage, public IPv4, load balancer, data transfer, logs, backups, or external API calls

| Host | Calculation | API compute estimate |
|---|---|---:|
| Google Cloud Run (`us-central1`, request-based) | 730 active hours use 1,314,000 vCPU-seconds and 2,628,000 GiB-seconds. After the free grants, 1,134,000 vCPU-seconds × $0.000024 plus 2,268,000 GiB-seconds × $0.0000025. | **$32.89/month** |
| Azure Container Apps (Consumption) | Same allowance usage: after the free grants, 1,134,000 vCPU-seconds and 2,268,000 GiB-seconds are billable. Apply the selected region's calculator rates. | **Use calculator** |
| AWS Fargate (`us-east-1`, Linux x86) | 2,628,000 seconds × 0.5 vCPU × $0.000011244 + 2,628,000 seconds × 1 GiB × $0.000001235. | **$18.02/month** |
| OCI Always Free VM | One VM hosting the API and data services, within 2 OCPUs / 12 GB RAM / 200 GB block storage and the applicable account limits. | **$0/month within limits** |

For Cloud Run, 0.5 vCPU / 1 GiB consumes the published request-based free compute grant in about 100 active hours/month. Azure's same-size allowance is also about 100 hours/month. With scale-to-zero, an idle API can use far fewer active hours; requests, startup, and minimum-instance settings affect actual billing. The compute figures above are not full-stack totals.

For a low-volume, no-user evaluation, Atlas Free plus Upstash Free and either Google Pub/Sub (within its 10-GiB monthly allowance) or AWS SQS (within its 1-million-request monthly allowance) can have a **$0 service subtotal**. Those are not Kafka-compatible, so they require producer/consumer adapters and a check of ordering and retry behavior. If Kafka must remain, the managed Kafka choices above have usage or capacity costs; Confluent Basic's first eCKU is free, but data/storage charges can still apply.

## Fill-in worksheet

Use the following for each service, with the billable quantity measured from that service's own usage report:

```text
Monthly service cost =
    max(0, quantity - free allowance) * unit price
  + fixed monthly charges
  + storage
  + network ingress/egress
  + logs/monitoring
  + backups
```

For the API container, track CPU-seconds, memory GiB-seconds, requests, and active hours separately. For Kafka, track cluster/partition or eCKU-hours, ingress/egress, retained GB-months, or provider-specific capacity units. For queue/pub-sub alternatives, track API requests, operation/message units, data volume, and retention. For MongoDB and Redis, track storage, operations/commands, and bandwidth. Do not subtract one product's free allowance from another product's usage.

| Input to collect | Your estimate |
|---|---:|
| Provider / region | |
| API active hours/month | |
| API vCPU and memory | |
| API requests/month | |
| MongoDB storage and monthly operations | |
| Redis data size, commands, and bandwidth | |
| Kafka eCKU-hours, ingress/egress GB, retained GB-months | |
| Cloud-to-database / internet egress | |
| Logs, backups, DNS/domain, and external APIs | |
| **Estimated monthly total** | |

## Recommendation for a no-user, no-spend phase

1. Decide whether Kafka semantics are a hard requirement. If these are ordinary work queues or pub/sub notifications, compare SQS FIFO or Pub/Sub first for their usage-based free quotas; expect producer and consumer changes. If Kafka must remain, run a small compatibility/cost test against Azure Event Hubs or OCI Streaming before committing. Do not provision MSK Serverless or Google Managed Kafka for an idle $0 phase without approving their fixed minimums.
2. Keep the API and data services in nearby regions where possible. Atlas can be hosted on AWS, Google Cloud, or Azure; matching its underlying region to the API reduces network latency and transfer charges.
3. Keep Atlas if preserving MongoDB and the configured Atlas Search implementation matters most. If you prefer a first-party database, prototype Firestore with MongoDB compatibility on GCP or Azure DocumentDB on Azure against the exact search pipeline and Liquibase changelog; AWS DocumentDB's trial is temporary.
4. If a hard $0 cloud invoice is more important than managed services, evaluate one OCI Always Free A1 VM for the complete stack. This trades managed operations and resilience for a single VM with no high availability; keep an independent backup of any data that matters. Verify every container image supports ARM64 before choosing A1, especially the Kafka image.
5. Set budgets/alerts and quotas before deployment, then review actual usage after the first month; budget alerts are notifications, not guaranteed spend caps. For a strict $0 limit, avoid enabling paid resources or converting to a billing plan that can charge for overages.
6. Before deployment, replace the local `localhost` endpoints and sample credentials with environment-based configuration and secrets. Verify a container build and the Java heap/memory requirement; the current repository has no Dockerfile.
7. Do not add a paid load balancer, NAT gateway, minimum warm replicas, reserved capacity, or production database tier until there is a measured need and an approved budget.

## Source links

Prices and quotas can change and may differ by region, account, product configuration, and currency. These official pages were checked on the date at the top of this document.

- [AWS Free Tier and account plans](https://aws.amazon.com/free/)
- [AWS ECS pricing](https://aws.amazon.com/ecs/pricing/)
- [AWS Fargate pricing and US East rate example](https://aws.amazon.com/fargate/pricing/)
- [Amazon MSK pricing](https://aws.amazon.com/msk/pricing/)
- [Amazon MSK Serverless overview and Kafka compatibility](https://docs.aws.amazon.com/msk/latest/developerguide/serverless.html)
- [Amazon SQS pricing](https://aws.amazon.com/sqs/pricing/)
- [Amazon DocumentDB pricing and one-month trial](https://aws.amazon.com/documentdb/pricing/)
- [Amazon DocumentDB API compatibility](https://docs.aws.amazon.com/documentdb/latest/developerguide/mongo-apis.html)
- [AWS Pricing Calculator](https://calculator.aws/)
- [Google Cloud Run pricing](https://cloud.google.com/run/pricing)
- [Google Cloud Free Tier](https://cloud.google.com/free/docs/free-cloud-features)
- [Google Cloud Pricing Calculator](https://cloud.google.com/products/calculator)
- [Google Cloud Managed Kafka pricing](https://cloud.google.com/managed-service-for-apache-kafka/pricing)
- [Google Managed Kafka minimum sizing](https://docs.cloud.google.com/managed-service-for-apache-kafka/docs/plan-cluster-size)
- [Google Cloud Pub/Sub pricing](https://cloud.google.com/pubsub/pricing)
- [Google Cloud Pub/Sub ordering keys](https://cloud.google.com/pubsub/docs/ordering)
- [Firestore with MongoDB compatibility overview](https://cloud.google.com/firestore/mongodb-compatibility/docs/overview)
- [Firestore Enterprise edition pricing and free quota](https://cloud.google.com/firestore/enterprise/pricing)
- [Firestore with MongoDB compatibility GA announcement](https://cloud.google.com/blog/products/databases/firestore-with-mongodb-compatibility-is-now-ga)
- [Azure Container Apps pricing](https://azure.microsoft.com/en-us/pricing/details/container-apps/)
- [Azure free account](https://azure.microsoft.com/en-us/free/)
- [Azure Pricing Calculator](https://azure.microsoft.com/en-us/pricing/calculator/)
- [Azure Event Hubs pricing](https://azure.microsoft.com/en-us/pricing/details/event-hubs/)
- [Kafka protocol support in Azure Event Hubs](https://learn.microsoft.com/en-us/azure/event-hubs/azure-event-hubs-apache-kafka-overview)
- [Azure Service Bus pricing](https://azure.microsoft.com/en-us/pricing/details/service-bus/)
- [Azure Service Bus message sessions](https://learn.microsoft.com/en-us/azure/service-bus-messaging/message-sessions)
- [Azure DocumentDB overview and compatibility](https://learn.microsoft.com/en-us/azure/documentdb/overview)
- [Azure DocumentDB free tier](https://learn.microsoft.com/en-us/azure/documentdb/free-tier)
- [Azure DocumentDB pricing](https://azure.microsoft.com/en-us/pricing/details/documentdb/)
- [Azure DocumentDB MongoDB query compatibility](https://learn.microsoft.com/en-us/azure/documentdb/compatibility-query-language)
- [OCI Always Free resource limits](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm)
- [OCI Free Tier](https://www.oracle.com/cloud/free/)
- [OCI Streaming overview](https://www.oracle.com/cloud/streaming/)
- [OCI Streaming pricing estimator](https://www.oracle.com/cloud/streaming/cost-estimator/)
- [OCI Streaming Kafka API support and limitations](https://docs.oracle.com/en-us/iaas/Content/Streaming/Tasks/kafkacompatibility.htm)
- [OCI Streaming Kafka client configuration](https://docs.oracle.com/en-us/iaas/Content/Streaming/Tasks/kafkacompatibility_topic-Configuration.htm)
- [MongoDB Atlas pricing](https://www.mongodb.com/pricing)
- [MongoDB Atlas Free cluster limitations](https://www.mongodb.com/docs/atlas/reference/free-shared-limitations/)
- [Upstash Redis pricing](https://upstash.com/pricing/redis)
- [Confluent Cloud pricing](https://www.confluent.io/pricing/)
- [Confluent Kafka cluster types](https://docs.confluent.io/cloud/current/clusters/cluster-types.html)
- [Confluent Cloud cluster setup quick start](https://docs.confluent.io/cloud/current/get-started/index.html)
- [Confluent Cloud Kafka client configuration](https://docs.confluent.io/cloud/current/client-apps/config-client.html)
- [Confluent Cloud API key authentication](https://docs.confluent.io/cloud/current/security/authenticate/workload-identities/service-accounts/api-keys/overview.html)
- [Roomies `MessageBroker` interface](../../roommates-api/src/main/java/com/roomies/api/service/MessageBroker.java)
- [Roomies Kafka producer configuration](../../roommates-api/src/main/java/com/roomies/api/configuration/kafka/KafkaProducerConfiguration.java)
- [Roomies roommate search implementation](../../roommates-api/src/main/java/com/roomies/api/service/SearchService.java)
