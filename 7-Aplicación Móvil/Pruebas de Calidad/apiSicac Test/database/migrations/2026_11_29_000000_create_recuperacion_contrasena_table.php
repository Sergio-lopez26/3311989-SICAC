<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Códigos temporales para recuperar la contraseña (un registro vigente por correo).
     */
    public function up(): void
    {
        Schema::create('recuperacion_contrasena', function (Blueprint $table) {
            $table->string('email')->primary();
            $table->string('codigo');                 //Código de 6 dígitos encriptado
            $table->unsignedTinyInteger('intentos')->default(0);
            $table->timestamp('expira_en');
            $table->timestamp('creado_en')->nullable();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('recuperacion_contrasena');
    }
};
