# Keep It Blocked infrastructure

AWS CDK stacks in C#. Settings for each environment are in `Configuration.cs`.

| Stack | Contains |
|---|---|
| `keep-it-blocked-shared-stack` | Docker image repository (ECR). Looks up the Route 53 zone |
| `keep-it-blocked-api-stack` | HTTP API Gateway, the function that checks API keys, the API function, the scheduled blocking status notifier function, the partner events notifier function and its SQS queues, certificate, DNS record, alarms |

All three .NET functions run the image built from `src/Api/lambda.Dockerfile`. They aren't in a VPC, so there's no NAT gateway to pay
for. The Postgres database is hosted separately and must accept connections from the internet, over TLS.

## Before the first deployment

Needs AWS CDK CLI 2.1152.0 or later: `npm install -g aws-cdk@latest`.

```bash
# Dev
export AWS_PROFILE=default AWS_REGION=us-east-2 CDK_ENVIRONMENT=development AWS_ACCOUNT_ID=$AWS_DEVIZOR_DEV_ACCOUNT_ID

# Prod
export AWS_PROFILE=prod AWS_REGION=us-east-2 CDK_ENVIRONMENT=production AWS_ACCOUNT_ID=$AWS_DEVIZOR_PROD_ACCOUNT_ID
aws sso login --profile $AWS_PROFILE
```

1. **Domain:** create the Route 53 hosted zone named in `Configuration.cs`, and delegate to it from the parent domain. If the
   domain has CAA records, allow `amazon.com`.
2. **Email:** in SES, verify `EmailDomain`, and ask AWS to take the account out of the SES sandbox. Until then, SES only
   delivers to addresses you've verified.
3. **Settings:** store these in SSM. The API reads everything under `/keep-it-blocked` when it starts.

```bash
# With a connection pooler such as Supabase's, use its transaction mode address and add "No Reset On Close=true".
aws ssm put-parameter --type SecureString --name "/keep-it-blocked/ConnectionStrings/Postgres" \
  --value "Host=<host>;Port=<port>;Database=<name>;Username=<user>;Password=<password>;SSL Mode=Require;Maximum Pool Size=5"

# signing-keys.json holds an array of private keys as JWKs. Delete the file afterwards. See "Signing keys" in src/Api/README.md.
aws ssm put-parameter --type SecureString --name "/keep-it-blocked/TokenSigningOptions/SigningKeys" --value file://signing-keys.json

# Every request needs this key in its X-API-Key header. Must be a String, because CloudFormation can't read a SecureString here.
aws ssm put-parameter --type String --name "/keep-it-blocked/x-api-key" --value "$(openssl rand -hex 32)"
```

Give the website the same key (`API_KEY`, see `src/Client/README.md`), and the Android app production's key (see
`src/KeepItBlocked.Android/README.md`). Anyone can extract it from the app, so it only keeps out casual traffic and isn't a
replacement for the bearer tokens. The API stack reads it when it's deployed, so run `cdk deploy` after changing it. Installed
apps keep sending the old key until they're updated.

## Building an environment from scratch

Run from `infrastructure`. The image has to be pushed before the API stack is created.

```bash
cdk bootstrap --context environment=$CDK_ENVIRONMENT
cdk deploy keep-it-blocked-shared-stack --context environment=$CDK_ENVIRONMENT

aws ecr get-login-password --region $AWS_REGION | docker login --username AWS --password-stdin $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com
docker build --platform linux/arm64 --provenance=false -t keep-it-blocked-api:latest -f ../src/Api/lambda.Dockerfile ..
docker tag keep-it-blocked-api:latest $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/keep-it-blocked-api-ecr-repository:latest
docker push $AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/keep-it-blocked-api-ecr-repository:latest

cdk deploy keep-it-blocked-api-stack --context environment=$CDK_ENVIRONMENT
```

Lambda rejects images with provenance attached, so `--provenance=false` is needed. Afterwards, confirm the alarm
subscription that AWS emails you.

## Database migrations

Nothing applies migrations on AWS. Before deploying code that has a new one, run this from `src/Api`:

```bash
dotnet ef database update --connection "<connection string>"
```

## Later deployments

Use the **Deploy API to Lambda** workflow, or push a new image and run:

```bash
for f in keep-it-blocked-api-lambda keep-it-blocked-api-blocking-status-notifier-lambda keep-it-blocked-api-partner-events-notifier-lambda; do
  aws lambda update-function-code --function-name $f --image-uri $IMAGE
done
```

If the stack changed too, run `cdk deploy` first, because new code may need new resources.
`cdk deploy` alone doesn't pick up a new image. Functions read SSM only when they start, so also run this after changing a parameter.

## Logs

```bash
aws logs tail keep-it-blocked-api-lambda-log-group --follow
aws logs tail keep-it-blocked-api-blocking-status-notifier-lambda-log-group --follow
aws logs tail keep-it-blocked-api-partner-events-notifier-lambda-log-group --follow
```
