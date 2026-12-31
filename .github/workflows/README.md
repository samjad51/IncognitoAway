# Letting GitHub Actions deploy to AWS

Do this once in each AWS account.

## 1. Create an IAM policy

```json
{
	"Version": "2012-10-17",
	"Statement": [
		{
			"Effect": "Allow",
			"Action": "ecr:GetAuthorizationToken",
			"Resource": "*"
		},
		{
			"Effect": "Allow",
			"Action": [
				"ecr:BatchCheckLayerAvailability",
				"ecr:GetDownloadUrlForLayer",
				"ecr:BatchGetImage",
				"ecr:PutImage",
				"ecr:InitiateLayerUpload",
				"ecr:UploadLayerPart",
				"ecr:CompleteLayerUpload"
			],
			"Resource": "arn:aws:ecr:eu-central-1:*:repository/keep-it-blocked-api-ecr-repository"
		},
		{
			"Effect": "Allow",
			"Action": [
				"lambda:UpdateFunctionCode",
				"lambda:GetFunction"
			],
			"Resource": "arn:aws:lambda:eu-central-1:*:function:keep-it-blocked-api-*"
		}
	]
}
```

## 2. Add GitHub as an identity provider

In IAM, open Identity providers and add an OpenID Connect provider. Skip this if the account already has it.

- Provider URL: `https://token.actions.githubusercontent.com`
- Audience: `sts.amazonaws.com`

## 3. Create a role

In IAM, create a role for that web identity, limit it to this repository, and attach the policy. In GitHub, create the
environments `development` and `production`, and set each one's `AWS_ROLE_ARN` secret to the role's ARN.
