using System;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos;
using Microsoft.AspNetCore.Http;
using Microsoft.Extensions.Logging;

namespace KeepItBlocked.Api.Middlewares;

public class ExceptionHandlerMiddleware
{
    private readonly RequestDelegate _next;
    private readonly ILogger<ExceptionHandlerMiddleware> _logger;

    public ExceptionHandlerMiddleware(RequestDelegate next, ILogger<ExceptionHandlerMiddleware> logger)
    {
        _next = next;
        _logger = logger;
    }

    public async Task Invoke(HttpContext httpContext)
    {
        try
        {
            await _next(httpContext);
        }
        catch (ErrorResponseException exception)
        {
            _logger.LogInformation("Request refused with status {StatusCode}: {Code}", exception.StatusCode, exception.ErrorResponse.Code);
            await WriteError(httpContext, exception.StatusCode, exception.ErrorResponse);
        }
        catch (Exception exception)
        {
            _logger.LogError(exception, "Request failed");
            await WriteError(httpContext, StatusCodes.Status500InternalServerError, ErrorResponses.InternalServerError);
        }
    }

    private static Task WriteError(HttpContext httpContext, int statusCode, ErrorResponse error)
    {
        httpContext.Response.StatusCode = statusCode;
        return httpContext.Response.WriteAsJsonAsync(error, JsonSerializerSettings.Default);
    }
}
