<?php

namespace App\Http\Controllers;

use App\Models\Paciente;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash; //Encriptación
use Illuminate\Support\Facades\Validator; //Validaciones
use Illuminate\Support\Facades\DB; //Para la insercion en rol_usuario

class PacienteControlador extends Controller
{
    //Obtiene todos los datos de la tabla --> get
    public function index(){
        $paciente = Paciente::all(); //Trae todos los datos
        if($paciente->isEmpty()){
            $data=[
                'message' => 'No existen pacientes registrados',
                'status' => 404 // Verifica si la ruta existe
            ];
            return response()->json($data, 404);
        }
        return response()->json($paciente, 200); //Solicitud exitosa
    }

    //Permite enviar datos o crear registros --> post
    public function store (Request $request){
        $validacion = Validator::make($request->all(),[
            'id_usuario' => 'required',
            'id_tipo_documento' => 'required',
            'numero_documento' => 'required',
            'email' => ['required', 'regex:/^[\w\.\-]+@([\w\-]+\.)+[a-zA-Z]{2,6}$/'], //Validacion de dominio
            'password' => 'required',
            'fecha_nacimiento' => 'required',
            'primer_nombre' => ['required', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'], //Validaciones como estaban en express pero ahora en php
            'segundo_nombre' => ['nullable', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'], //nullable es como el null
            'primer_apellido' => ['required', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'segundo_apellido' => ['nullable', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'numero_celular' => 'required',
            'tipo_sangre' => 'required',
            'genero' => 'required',
            'nombre_acudiente' => ['nullable', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'documento_acudiente' => 'nullable',
            'estado_paciente' => 'required'
        ],[ //Aqui los mensajes, si es diferente a express XD
            'email.required' => 'El correo electrónico es obligatorio.',
            'email.regex' => 'El correo debe tener un formato válido (ejemplo: usuario@dominio.com).',
            'primer_nombre.required' => 'El Primer nombre es obligatorio.',
            'primer_nombre.regex' => 'El Primer nombre solo debe contener letras y tildes',
            'segundo_nombre.regex' => 'El Segundo nombre solo debe contener letras y tildes',
            'primer_apellido.required' => 'El Primer apellido es obligatorio.',
            'primer_apellido.regex' => 'El Primer apellido solo debe contener letras y tildes',
            'segundo_apellido.regex' => 'El Segundo apellido solo debe contener letras y tildes',
            'nombre_acudiente.regex' => 'El Nombre del acudiente solo debe contener letras y tildes',
        ]);

        if($validacion->fails()){
            $data = [
                'message' => 'Error en la validacion de los datos',
                'errors' => $validacion->errors(),
                'status' => 400 //Datos enviados no cumplen con la validacion
            ];
            return response()->json($data, 400);
        }

        $paciente = Paciente::create([
            'id_usuario' => $request->id_usuario,
            'id_tipo_documento' => $request->id_tipo_documento,
            'numero_documento' => $request->numero_documento,
            'email' => $request->email,
            'password' => Hash::make($request->password), //->para encriptar
            'fecha_nacimiento' => $request->fecha_nacimiento,
            'primer_nombre' => $request->primer_nombre,
            'segundo_nombre' => $request->segundo_nombre,
            'primer_apellido' => $request->primer_apellido,
            'segundo_apellido' => $request->segundo_apellido,
            'numero_celular' => $request->numero_celular,
            'tipo_sangre' => $request->tipo_sangre,
            'genero' => $request->genero,
            'nombre_acudiente' => $request->nombre_acudiente,
            'documento_acudiente' => $request->documento_acudiente,
            'estado_paciente' => $request->estado_paciente
            
        ]);

        if(!$paciente){
            $data = [
                'message' => 'Error al crear el Paciente',
                'status' => 500 //Error interno del servidor, ejemplo, un error de sintaxis
            ];
            return response()->json($data, 500);
        }

        //Esto para asignar el rol de paciente automáticamente
        DB::table('rol_usuario')->insert([
            'id_usuario' => $request->id_usuario,
            'id_rol' => 3
        ]);

        $data = [
            'message' => 'Paciente Creado Correctamente',
            'paciente' => $paciente,
            'status' => 201 //Recurso Creado Correctamente
        ];
        return response()->json($data, 201);
    }

    //Busca un registro
    public function show($id){
        $paciente = Paciente::find($id);
        if(!$paciente){
            $data =[
                'message' => 'Paciente no encontrado',
                'status' => 404 //Verifica si la ruta existe
            ];

            return response()->json($data, 404);
        }

        $data =[
            'paciente'=>$paciente,
            'status'=> 200 //Solicitud exitosa
        ];
        return response()->json($data, 200);
    }

    //Permite eliminar registros --> delete
    public function destroy($id){
        $paciente = Paciente::find($id);
        if(!$paciente){
            $data = [
                'message' => 'Paciente no encontrado',
                'status' => 404 //Verifica si la ruta existe
            ];
            return response()->json($data, 404);
        }

        $paciente->delete();
        $data = [
            'message' => "Paciente eliminado",
            'status' => 200 //Solicitud exitosa
        ];
        return response()->json($data, 200);
    }

    //Permite actualizar registros --> put
    public function update(Request $request, $id){
        $paciente = Paciente::find($id);
        if(!$paciente){
            $data = [
                'message' => 'Paciente no encontrado',
                'status' => 404 //Verifica si la ruta existe
            ];
            return response()->json($data, 404);
        }
        $validacion = Validator::make($request->all(),[
            'id_usuario' => 'required',
            'id_tipo_documento' => 'required',
            'numero_documento' => 'required',
            'email' => ['required', 'regex:/^[\w\.\-]+@([\w\-]+\.)+[a-zA-Z]{2,6}$/'],
            'password' => 'nullable|min:8', //Con esto ya deja que se actualice en la apk sin editar el pass
            'fecha_nacimiento' => 'required',
            'primer_nombre' => ['required', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'segundo_nombre' => ['nullable', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'], //nullable es como el null
            'primer_apellido' => ['required', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'segundo_apellido' => ['nullable', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'numero_celular' => 'required',
            'tipo_sangre' => 'required',
            'genero' => 'required',
            'nombre_acudiente' => ['nullable', 'regex:/^[a-zA-ZáéíóúÁÉÍÓÚüÜñÑ ]+$/u'],
            'documento_acudiente' => 'nullable',
            'estado_paciente' => 'required'
        ]);

        if($validacion->fails()){
            $data = [
                'message' => 'Error en la validacion de los datos',
                'errors' => $validacion->errors(),
                'status' => 400 //Datos enviados no cumplen con la validacion
            ];
            return response()->json($data, 400);
        }

        $paciente->id_usuario = $request->id_usuario;
        $paciente->id_tipo_documento = $request->id_tipo_documento;
        $paciente->numero_documento = $request->numero_documento; 
        $paciente->email = $request->email;
        //Inicializamos $nuevaPassword en null para evitar el Error 500 (Undefined variable)
        $nuevaPassword = null;
        //Falta lo de que acepte ******** y encripte al editar pass, como en el backend -> Hecho con lo siguiente:
        //Con este añadido solo encriptara y actualizara la contraseña/pass si es diferente a los 8 asteriscos que se dejan por defaul para privacidad
        if ($request->filled('password') && $request->password !== '********') {
            $nuevaPassword = Hash::make($request->password);
            $paciente->password = $nuevaPassword;
        }
        $paciente->fecha_nacimiento = $request->fecha_nacimiento;
        $paciente->primer_nombre = $request->primer_nombre;
        $paciente->segundo_nombre = $request->segundo_nombre;
        $paciente->primer_apellido = $request->primer_apellido;
        $paciente->segundo_apellido = $request->segundo_apellido;
        $paciente->numero_celular = $request->numero_celular;
        $paciente->tipo_sangre = $request->tipo_sangre;
        $paciente->genero = $request->genero;
        $paciente->nombre_acudiente = $request->nombre_acudiente;
        $paciente->documento_acudiente = $request->documento_acudiente;
        $paciente->estado_paciente = $request->estado_paciente;

        //Update: Ya acepta el encriptado de bcrypt
        $paciente->save(); //Acá propiamente se actualiza el registro

        // Con esto sincronizamos la tabla usuario usando la relación belongsTo() del modelo
        if ($paciente->usuario) {
            $paciente->usuario->email = $request->email;
            if ($nuevaPassword !== null) {
                $paciente->usuario->password = $nuevaPassword;
            }
            $paciente->usuario->save();
        }

        $data = [
            'message' => 'Paciente Actualizado',
            'paciente' => $paciente,
            'status' => 200 //Solicitud Exitosa
        ];
        return response()->json($data, 200);
    }
}
