using System;
using KeepItBlocked.Dtos;
using Microsoft.AspNetCore.Http;

namespace KeepItBlocked.Api.Exceptions;

public abstract class ErrorResponseException(int statusCode, ErrorResponse errorResponse) : Exception(errorResponse.Message)
{
    public int StatusCode { get; } = statusCode;
    public ErrorResponse ErrorResponse { get; } = errorResponse;
}

public class UnauthorizedException() : ErrorResponseException(StatusCodes.Status401Unauthorized, ErrorResponses.Unauthorized);

public class NotFoundException() : ErrorResponseException(StatusCodes.Status404NotFound, ErrorResponses.NotFound);

public class TooManyRequestsException() : ErrorResponseException(StatusCodes.Status429TooManyRequests, ErrorResponses.TooManyRequests);
