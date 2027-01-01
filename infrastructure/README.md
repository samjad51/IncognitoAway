# Keep It Blocked infrastructure

AWS CDK stacks in C#. Settings for each environment are in `Configuration.cs`.

| Stack | Contains |
|---|---|
| `keep-it-blocked-shared-stack` | Docker image repository (ECR). Looks up the Route 53 zone |
| `keep-it-blocked-api-stack` | API Gateway, the API function, the scheduled blocking status notifier function, certificate, DNS record, alarms |

Both functions run the image built from `src/Api/lambda.Dockerfile`. They aren't in a VPC, so there's no NAT gateway to pay
for. The Postgres database is hosted separately and must accept connections from the internet, over TLS.

## Before the first deployment

Needs AWS CDK CLI 2.1152.0 or later: `npm install -g aws-cdk@latest`.

```bash
# Dev: AWS_PROFILE=default, CDK_ENVIRONMENT=development. Prod: AWS_PROFILE=prod, CDK_ENVIRONMENT=production.
export AWS_PROFILE=default AWS_REGION=eu-central-1 CDK_ENVIRONMENT=development
export AWS_ACCOUNT_ID=<account id>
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

# Signs device tokens. Don't change it later: see src/Api/README.md.
aws ssm put-parameter --type SecureString --name "/keep-it-blocked/DeviceTokenOptions/SigningKey" --value "$(openssl rand -base64 48)"

# unlock-key.json holds the private key. Delete the file afterwards.
aws ssm put-parameter --type SecureString --name "/keep-it-blocked/UnlockCodeOptions/PrivateKeyJwk" --value file://unlock-key.json
```

## Building an environment from scratch

Run from `infrastructure`. The image has to be pushed before the API stack is created.

```bash
cdk bootstrap aws://$AWS_ACCOUNT_ID/$AWS_REGION   # once for each account and region
cdk deploy keep-it-blocked-shared-stack --context environment=$CDK_ENVIRONMENT

export IMAGE=$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com/keep-it-blocked-api-ecr-repository:latest
aws ecr get-login-password | docker login --username AWS --password-stdin ${IMAGE%%/*}
docker build --platform linux/arm64 --provenance=false -t $IMAGE -f ../src/Api/lambda.Dockerfile ..
docker push $IMAGE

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
for f in keep-it-blocked-api-lambda keep-it-blocked-api-blocking-status-notifier-lambda; do
  aws lambda update-function-code --function-name $f --image-uri $IMAGE
done
```

`cdk deploy` alone doesn't pick up a new image. Functions read SSM only when they start, so also run this after changing a parameter.

## Logs

```bash
aws logs tail keep-it-blocked-api-lambda-log-group --follow
aws logs tail keep-it-blocked-api-blocking-status-notifier-lambda-log-group --follow
```
