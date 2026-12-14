# ADR 003: Cloud Deployment Strategy

**Status:** Accepted

## Context

The API needs a container-based deployment path, automated build and deployment workflows, and a managed AWS runtime. The initial team and workload do not justify the added operational complexity of Kubernetes.

## Options considered

- Docker images deployed to Amazon ECS with AWS Fargate.
- Amazon EKS with Kubernetes for orchestration.
- Long-running Amazon EC2 instances managed directly.

## Decision

The application will be packaged as Docker containers, built and deployed through GitHub Actions, and run on Amazon ECS Fargate. Amazon RDS PostgreSQL will provide the managed database service.

## Rationale

- ECS Fargate provides managed container execution without server or cluster node management.
- GitHub Actions provides a straightforward CI/CD integration for this repository.
- Docker creates a consistent artifact across local, test, and production environments.
- ECS Fargate is simpler than EKS for the expected scale and current operational needs.

## Consequences

- AWS infrastructure, IAM roles, networking, and service configuration must be maintained explicitly.
- Deployment tasks and CI workflows must use least-privilege credentials.
- ECS service configuration replaces Kubernetes manifests and controllers.
- Kubernetes can be reconsidered only if a concrete requirement emerges that ECS Fargate cannot satisfy.
