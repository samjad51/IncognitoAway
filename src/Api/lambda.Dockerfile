# The image for both Lambda functions: the API and the blocking status notifier.
FROM --platform=$BUILDPLATFORM mcr.microsoft.com/dotnet/sdk:10.0 AS publish
ARG TARGETARCH
WORKDIR /source
COPY ["Directory.Packages.props", "./"]
COPY ["src/Api/Api.csproj", "src/Api/"]
COPY ["src/Dtos/Dtos.csproj", "src/Dtos/"]
RUN dotnet restore "src/Api/Api.csproj" -a $TARGETARCH -p:PublishReadyToRun=true
COPY src/Api src/Api
COPY src/Dtos src/Dtos
RUN dotnet publish "src/Api/Api.csproj" -c Release -o /publish --no-restore --no-self-contained -a $TARGETARCH -p:PublishReadyToRun=true

FROM public.ecr.aws/lambda/dotnet:10
COPY --from=publish /publish ${LAMBDA_TASK_ROOT}
CMD ["KeepItBlocked.Api"]
