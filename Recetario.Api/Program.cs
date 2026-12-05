using Recetario.Api.Middleware;
using Recetario.Application;
using Recetario.Infrastructure;
using Scalar.AspNetCore;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddControllers();
builder.Services.AddOpenApi();
builder.Services.AddApplication();
builder.Services.AddInfrastructure(builder.Configuration, builder.Environment.ContentRootPath);

var app = builder.Build();

app.UseMiddleware<ManejoErroresMiddleware>();

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi();
    app.MapScalarApiReference();
}

// En desarrollo la API corre solo con http (puerto 5009) para que el emulador la use en 10.0.2.2:5009.
if (!app.Environment.IsDevelopment())
    app.UseHttpsRedirection();
app.MapControllers();

app.Run();
