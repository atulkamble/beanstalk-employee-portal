# Employee Management System on AWS Elastic Beanstalk

Training lab: add and list records with a responsive interface and persistent database. This is a starter application, not a production-ready authenticated service. Do not expose it to untrusted users or store real personal data.

## Architecture
```mermaid
flowchart TD
 U[Browser] --> EB[Elastic Beanstalk / EC2]
 EB --> DB[Database / Amazon RDS]
 EB --> CW[CloudWatch logs]
```
Platform: Java SE Corretto 21 on AL2023. Database: MySQL.

## 1. Clone
```bash
git clone https://github.com/atulkamble/beanstalk-employee-portal.git
cd beanstalk-employee-portal
```

## 2. Install prerequisites on macOS
Install Homebrew from https://brew.sh first.
```bash
brew install openjdk@21 maven mysql
brew services start mysql
export JAVA_HOME="$(brew --prefix openjdk@21)/libexec/openjdk.jdk/Contents/Home"
```

## 3. Install prerequisites on Windows
Use PowerShell and Windows Package Manager. If a package ID is unavailable, use the vendor installer. Restart terminal and verify runtime and database client are on PATH. Start the database Windows service.
```powershell
winget install Amazon.Corretto.21
winget install Apache.Maven
winget install Oracle.MySQL
```

## 4. Create local database
Open mysql -u root -p (or your configured administrator) and execute:
```sql
CREATE DATABASE appdb;
CREATE USER 'appuser'@'localhost' IDENTIFIED BY 'local-change-me';
GRANT ALL ON appdb.* TO 'appuser'@'localhost';
```
Use the sample password only for local disposable labs.

## 5. Manual run on macOS
```bash
export DB_HOST=127.0.0.1 DB_NAME=appdb DB_USER=appuser DB_PASSWORD=local-change-me
mvn clean package
java -jar target/application.jar
```
## 6. Manual run on Windows (PowerShell)
```powershell
$env:DB_HOST="127.0.0.1"
$env:DB_NAME="appdb"
$env:DB_USER="appuser"
$env:DB_PASSWORD="local-change-me"
mvn clean package
java -jar target/application.jar
```
Open http://localhost:5000/ and add a sample record. Refresh and verify persistence. Health: http://localhost:5000/health.


## 7. Deploy to AWS Elastic Beanstalk (console)
1. Select a region and create a separate RDS MySQL instance, database appdb, in the same VPC as the intended environment. Keep RDS private. Create an application database user with schema permissions; do not use the master user in the app.
2. Open Elastic Beanstalk > Create application > Web server environment. Application name: beanstalk-employee-portal. Environment: beanstalk-employee-portal-env.
3. Select managed platform Java SE Corretto 21 on AL2023. Choose Single instance for a low-cost lab. Select the service role and EC2 instance profile (create them with appropriate Elastic Beanstalk managed policies if missing). Choose the VPC/subnets.
4. Prepare source bundle: Build with `mvn clean package`. Create a ZIP with `target/application.jar` renamed/copied to `application.jar` at the ZIP root, plus `Procfile`. macOS: `mkdir -p bundle && cp target/application.jar Procfile bundle/ && (cd bundle && zip ../deploy.zip application.jar Procfile)`. Windows: `New-Item -ItemType Directory -Force bundle; Copy-Item target/application.jar,Procfile bundle; Compress-Archive -Path bundle/* -DestinationPath deploy.zip -Force`.
5. Upload deploy.zip as application code. Configure environment properties DB_HOST (RDS endpoint), DB_NAME, DB_USER, DB_PASSWORD. Prefer Secrets Manager environment secret integration on supported platform versions; never commit credentials.
6. Allow inbound 3306 on the RDS security group from the environment EC2 security group only. Ensure outbound and VPC routing permit access.
7. Create environment, wait for health, then open the environment URL and /health. Add a record and verify it persists. Restrict access to trusted lab clients; this sample has no authentication.
8. For load-balanced environments configure process health check path /health. It checks the process, not database readiness.

## 8. AWS CLI verification and updates
Install AWS CLI v2 from https://aws.amazon.com/cli/ and authenticate using an approved profile (e.g. aws configure sso).
```bash
aws sts get-caller-identity
aws elasticbeanstalk describe-environments --application-name beanstalk-employee-portal
aws elasticbeanstalk describe-events --environment-name beanstalk-employee-portal-env --max-items 10
```
For subsequent releases, rebuild the ZIP, then Console > Environment > Upload and deploy. For CLI releases use an existing private S3 bucket in the same region:
```bash
aws s3 cp deploy.zip s3://YOUR_BUCKET/beanstalk-employee-portal/v1.zip
aws elasticbeanstalk create-application-version --application-name beanstalk-employee-portal --version-label v1 --source-bundle S3Bucket=YOUR_BUCKET,S3Key=beanstalk-employee-portal/v1.zip
aws elasticbeanstalk update-environment --environment-name beanstalk-employee-portal-env --version-label v1
```
Replace YOUR_BUCKET and use a unique version label and key per release. Use the same region throughout.

## 9. Troubleshooting
Check Elastic Beanstalk Events and Logs; verify platform/runtime, source ZIP root, database credentials, security groups and local build. A successful /health response does not guarantee DB connectivity.

## 10. Cleanup
```bash
aws elasticbeanstalk terminate-environment --environment-name beanstalk-employee-portal-env
```
After termination, separately delete the lab RDS instance (choose snapshot policy deliberately), unused snapshots, uploaded S3 bundles and other lab-only resources. Check billing. RDS, EC2 and load balancers can incur charges.
