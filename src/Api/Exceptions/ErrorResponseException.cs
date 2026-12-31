using System;
using KeepItBlocked.Dtos;
using Microsoft.AspNetCore.Http;

namespace KeepItBlocked.Api.Exceptions;

/// <summary>An error that's returned to the caller with its own status code.</summary>
public abstract class ErrorResponseException(int statusCode, ErrorResponse errorResponse) : Exception(errorResponse.Message)
{
    public int StatusCode { get; } = statusCode;
    public ErrorResponse ErrorResponse { get; } = errorResponse;
}

public class BadRequestException() : ErrorResponseException(StatusCodes.Status400BadRequest, ErrorResponses.BadRequest);

public class UnauthorizedException() : ErrorResponseException(StatusCodes.Status401Unauthorized, ErrorResponses.Unauthorized);

public class NotFoundException() : ErrorResponseException(StatusCodes.Status404NotFound, ErrorResponses.NotFound);

public class TooManyRequestsException() : ErrorResponseException(StatusCodes.Status429TooManyRequests, ErrorResponses.TooManyRequests);
