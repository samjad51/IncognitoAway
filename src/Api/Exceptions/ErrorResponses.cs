using KeepItBlocked.Dtos;

namespace KeepItBlocked.Api.Exceptions;

public static class ErrorResponses
{
    public static readonly ErrorResponse BadRequest = new() { Code = "BAD_REQUEST", Message = "Please check any inputs and try again." };
    public static readonly ErrorResponse Unauthorized = new() { Code = "UNAUTHORIZED", Message = "A valid token is required." };
    public static readonly ErrorResponse NotFound = new() { Code = "NOT_FOUND", Message = "The resource could not be found." };
    public static readonly ErrorResponse TooManyRequests = new() { Code = "TOO_MANY_REQUESTS", Message = "Too many requests. Please try again later." };
    public static readonly ErrorResponse InternalServerError = new() { Code = "INTERNAL_SERVER_ERROR", Message = "Sorry something went wrong." };
}
