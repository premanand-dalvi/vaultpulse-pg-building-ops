# VaultPulse PG & Building Command

[![Cloud](https://img.shields.io/badge/Cloud-AWS%20EKS%20%7C%20Route%2053-FF9900?style=for-the-badge&logo=amazonaws)](https://aws.amazon.com/)
[![IaC](https://img.shields.io/badge/IaC-Terraform-7B42BC?style=for-the-badge&logo=terraform)](https://www.terraform.io/)
[![Containers](https://img.shields.io/badge/Containers-Docker%20%7C%20Kubernetes-326CE5?style=for-the-badge&logo=kubernetes)](https://kubernetes.io/)
[![CI/CD](https://img.shields.io/badge/CI%2FCD-Jenkins%20%7C%20SonarQube%20%7C%20Trivy-D24939?style=for-the-badge&logo=jenkins)](https://www.jenkins.io/)
[![Stack](https://img.shields.io/badge/Stack-Spring%20Boot%20%7C%20React%20%7C%20PostgreSQL-10B981?style=for-the-badge)](#tech-stack)

**VaultPulse PG & Building Command** is a full-stack PG hostel and residential building operations platform deployed on **AWS EKS (`ap-south-1`)** using **Terraform**, **Jenkins**, **SonarQube**, **Docker**, **Trivy**, and **Kubernetes** (with Helm chart support).

* **Demo Status:** Live demo on request *(EKS worker nodes are scaled to `0` or torn down when idle to optimize AWS costs)*
* **Architecture Focus:** Infrastructure as Code, automated CI/CD with code quality and container vulnerability scanning, Kubernetes workload orchestration, and role-based PG/building operations.

---

## Project Screenshots & Pipeline Proof

### 1. Owner / Building Admin Command Center
![Owner Command Center](docs/images/01-owner-dashboard.png)

### 2. Customer / Resident Self-Service Portal
![Resident Self-Service Portal](docs/images/02-resident-portal.png)

### 3. Jenkins Automated CI/CD & EKS Deployment Pipeline
![Jenkins CI/CD Pipeline](docs/images/03-cicd-pipeline.png)

---

## Problem Statement & Solution

Managing PG accommodations, shared rooms, individual beds, monthly rent collection, electricity meter splits, room-leave requests, visitor passes, and resident complaints across spreadsheets or chat threads causes missed payments and poor operational tracking.

**VaultPulse PG & Building Command** separates **Owner Control** from **Resident Self-Service**:
* **Protected Owner Vault:** Secured via an owner passkey injected at runtime through **Kubernetes Secrets** (`OWNER_PASSKEY`), never hardcoded in source control.
* **Admin-Approved Resident Portal:** Only residents whose email is explicitly added by the owner can sign in.
* **Real-Time Operational Metrics:** Live tracking for Total Beds, Occupied vs. Vacant Beds, Collected vs. Pending Rent, Electricity Meter Units, and Open Tickets.

---

## Core Features

### 1. Owner / Building Admin Command Center (`ADMIN`)
* **Secret-Backed Owner Authentication:** Validates owner passkey against environment configuration loaded from Kubernetes Secrets.
* **Interactive Building & Room Map:** Filter by building, inspect floors and rooms, and select any bed card to update details.
* **Complete Room & Bed CRUD:** Add rooms/beds, assign residents, update monthly rent and electricity meter units (`INR 9/unit` auto-split), update occupancy (`VACANT`, `OCCUPIED`, `LEAVE_REQUESTED`) or rent status (`PAID`, `PENDING`), and remove units.
* **Authorized Customer Roster:** Add or revoke approved resident emails linked to specific rooms and beds.
* **Notice Board & Unified Inbox:** Broadcast building announcements and resolve resident rent receipts, leave requests, visitor gate passes, and maintenance tickets.

### 2. Customer / Resident Self-Service Portal (`CUSTOMER`)
* **Owner-Verified Email Sign-In:** Access restricted to approved resident email addresses.
* **Room, Bed & Utility Breakdown:** View assigned building, floor, room, bed, monthly rent, meter units, utility share, and payment status.
* **Self-Service Actions:** Pay monthly rent + utility share, submit room-leave requests, raise visitor gate passes, and send complaints/messages to the owner.

---

## Repository Structure

    vaultpulse-pg-building-ops/
    ├── terraform/
    │   └── main.tf                  # VPC, subnets, IAM roles, and AWS EKS cluster provisioning
    ├── jenkins/
    │   ├── Jenkinsfile.infra        # Terraform init, plan, manual approval, and apply pipeline
    │   └── Jenkinsfile.app          # Maven build, SonarQube scan, Docker build, Trivy scan & EKS deploy
    ├── k8s/                         # Kubernetes Deployments, Services, StatefulSet, PVC, ConfigMap & Secret template
    ├── helm/                        # Helm chart templates & values for templated Kubernetes releases
    ├── backend/                     # Spring Boot REST API
    ├── frontend/                    # React + Vite frontend
    ├── docs/images/                 # Application & pipeline screenshots
    └── README.md

---

## Architecture & CI/CD Flow

    Developer (GitHub main)
            |
            +---> [1] Jenkins Infrastructure Pipeline (jenkins/Jenkinsfile.infra)
            |           └── Terraform Init -> Plan -> Approval -> Apply (AWS VPC + EKS)
            |
            +---> [2] Jenkins Application CI/CD Pipeline (jenkins/Jenkinsfile.app)
                        ├── Maven Build & Compile Verification (Spring Boot)
                        ├── SonarQube Static Code Quality Analysis
                        ├── Docker Image Build & Registry Push (Backend & Frontend)
                        ├── Trivy Container & Filesystem Security Scan
                        └── Helm / Kubernetes Rolling Deployment to AWS EKS (vaultpulse namespace)
                              ├── Frontend (React + Nginx)
                              ├── Backend (Spring Boot REST API)
                              └── PostgreSQL (StatefulSet + EBS PersistentVolumeClaim)

---

## Tech Stack

| Layer | Technologies Used |
| :--- | :--- |
| **Frontend** | React, Vite, Axios, Nginx |
| **Backend** | Java 17+, Spring Boot, Spring Web, Spring Data JPA |
| **Database** | PostgreSQL (`StatefulSet` + AWS EBS `PersistentVolumeClaim`) |
| **Infrastructure as Code** | Terraform (`AWS VPC`, `IAM`, `EKS`) |
| **CI/CD & DevSecOps** | Jenkins (`Declarative Pipelines`), Maven, SonarQube, Docker, Trivy |
| **Orchestration & Cloud** | AWS EKS (`ap-south-1`), Kubernetes (`ConfigMap`, `Secret`, `Ingress`), Helm, Route 53 |

---

## REST API Endpoints (`/api/pg`)

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `POST` | `/api/pg/auth/owner-login` | Validates owner passkey and opens Admin session |
| `POST` | `/api/pg/auth/customer-login` | Verifies owner-approved resident email |
| `GET / POST` | `/api/pg/units` | List all rooms/beds or add a new bed |
| `PUT / DELETE` | `/api/pg/units/{id}` | Update or remove a specific room/bed |
| `POST` | `/api/pg/units/{id}/pay-rent` | Mark rent + utility share paid and log receipt |
| `POST` | `/api/pg/units/{id}/leave-request` | Submit room leave notice and notify owner |
| `GET / POST` | `/api/pg/residents` | Manage allowed resident emails |
| `GET / POST` | `/api/pg/announcements` | Publish or fetch building notices |
| `GET / POST` | `/api/pg/messages` | Direct messages, complaints, feedback, and visitor passes |
| `PATCH` | `/api/pg/messages/{id}/resolve` | Owner reply and ticket resolution |
| `GET` | `/api/pg/summary` | Live occupancy, rent, meter, and alert KPIs |

---

## Operations & AWS Cost Optimization

* **Cluster Health Checks:** Verify workload readiness via `kubectl get pods,svc,ingress -n vaultpulse` and inspect backend logs via `kubectl logs`.
* **Endpoint Monitoring:** External HTTP health checks configured via UptimeRobot during active demo windows.
* **Cost Discipline:** EKS managed node groups are scaled down to `0` (`desiredSize=0`) or torn down after testing/demos to eliminate idle EC2 billing.

---

## Author

**Premanand Dalvi** — Cloud & DevOps Engineer  
GitHub: [https://github.com/premanand-dalvi](https://github.com/premanand-dalvi)
