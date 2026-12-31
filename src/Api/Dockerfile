# Runs the API as a normal web server, for local use. AWS uses lambda.Dockerfile.
FROM --platform=$BUILDPLATFORM mcr.microsoft.com/dotnet/sdk:10.0 AS publish
ARG TARGETARCH
WORKDIR /source
COPY ["Directory.Packages.props", "./"]
COPY ["src/Api/Api.csproj", "src/Api/"]
COPY ["src/Dtos/Dtos.csproj", "src/Dtos/"]
RUN dotnet restore "src/Api/Api.csproj" -a $TARGETARCH
COPY src/Api src/Api
COPY src/Dtos src/Dtos
RUN dotnet publish "src/Api/Api.csproj" -c Release -o /publish --no-restore --no-self-contained -a $TARGETARCH

FROM mcr.microsoft.com/dotnet/aspnet:10.0
WORKDIR /app
COPY --from=publish /publish .
EXPOSE 8080
USER $APP_UID
ENTRYPOINT ["dotnet", "KeepItBlocked.Api.dll"]
