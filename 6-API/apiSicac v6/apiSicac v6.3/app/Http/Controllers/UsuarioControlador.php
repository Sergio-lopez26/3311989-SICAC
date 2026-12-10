<?php

namespace App\Http\Controllers;

use App\Models\Usuario;
use App\Models\Medico;
use App\Models\Paciente;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash; //Encriptación
use Illuminate\Support\Facades\Validator; //Validaciones
use Tymon\JWTAuth\Facades\JWTAuth; //Con esto tendremos un token provisional para podeer registrar paciente

class UsuarioControlador extends Controller
{
    //Obtiene todos los datos de la tabla --> get
    public function index(){
        $usuario = Usuario::all(); //Trae todos los datos
        if($usuario->isEmpty()){
            $data=[
                'message' => 'No existen usuarios registrados',
                'status' => 404 // Verifica si la ruta existe
            ];
            return response()->json($data, 404);
        }
        return response()->json($usuario, 200); //Solicitud exitosa
    }

    //Permite enviar datos o crear registros --> post
    public function store (Request $request){
        $validacion = Validator::make($request->all(),[
            'email' => ['required', 'regex:/^[\w\.\-]+@([\w\-]+\.)+[a-zA-Z]{2,6}$/'], //Validacion de dominio
            'password' => 'required|min:8'
        ],[
            'email.required' => 'El correo electrónico es obligatorio.',
            'email.regex' => 'El correo debe tener un formato válido (ejemplo: usuario@dominio.com).',
            'password.required' => 'La contraseña es obligatoria.',
            'password.min' => 'La contraseña debe tener mínimo 8 caracteres.'
        ]);

        if($validacion->fails()){
            $data = [
                'message' => 'Error en la validacion de los datos',
                'errors' => $validacion->errors(),
                'status' => 400 //Datos enviados no cumplen con la validacion
            ];
            return response()->json($data, 400);
        }

        //Si el correo ya está registrado en la tabla usuario
        $usuarioExistente = Usuario::where('email', $request->email)->first();

        if ($usuarioExistente) {
            $esMedico = Medico::where('id_usuario', $usuarioExistente->id)->exists();
            $esPaciente = Paciente::where('id_usuario', $usuarioExistente->id)->exists();

            //Si existe en usuario pero no es médico ni paciente
            if (!$esMedico && !$esPaciente && $usuarioExistente->id != 1) {
                 $token = JWTAuth::fromUser($usuarioExistente);
                return response()->json([
                    'message' => 'Usuario ya registrado pero registro incompleto',
                    'registroIncompleto' => true,
                    'usuario' => $usuarioExistente,
                    'token' => $token, //Provisional
                    'status' => 200
                ], 200);
            }

            //Si ya existe y tiene perfil completo
            return response()->json([
                'message' => 'Este correo electrónico ya está registrado con un perfil activo.',
                'status' => 400
            ], 400);
        }

        //Si no existía, se crea normalmente
        $usuario = Usuario::create([
            'email' => $request->email,
            'password' => Hash::make($request->password), //->para encriptar
        ]);


        if(!$usuario){
            $data = [
                'message' => 'Error al crear el Usuario',
                'status' => 500 //Error interno del servidor, ejemplo, un error de sintaxis
            ];
            return response()->json($data, 500);
        }

        //Esto aquí es para generar un token provisional si no hay un usuario logueado -> Esto para poder acceder a registrar paciente
        $token = JWTAuth::fromUser($usuario);


        $data = [
            'message' => 'Usuario Creado Correctamente',
            'usuario' => $usuario,
            'token' => $token,
            'status' => 201 //Recurso Creado Correctamente
        ];
        return response()->json($data, 201);
    }

    //Busca un registro
    public function show($id){
        $usuario = Usuario::find($id);
        if(!$usuario){
            $data =[
                'message' => 'Usuario no encontrado',
                'status' => 404 //Verifica si la ruta existe
            ];

            return response()->json($data, 404);
        }

        $data =[
            'usuario'=>$usuario,
            'status'=> 200 //Solicitud exitosa
        ];
        return response()->json($data, 200);
    }

    //Permite eliminar registros --> delete
    public function destroy($id){
        $usuario = Usuario::find($id);
        if(!$usuario){
            $data = [
                'message' => 'Usuario no encontrado',
                'status' => 404 //Verifica si la ruta existe
            ];
            return response()->json($data, 404);
        }

        $usuario->delete();
        $data = [
            'message' => "Usuario eliminado",
            'status' => 200 //Solicitud exitosa
        ];
        return response()->json($data, 200);
    }

    //Permite actualizar registros --> put
    public function update(Request $request, $id){
        $usuario = Usuario::find($id);
        if(!$usuario){
            $data = [
                'message' => 'Usuario no encontrado',
                'status' => 404 //Verifica si la ruta existe
            ];
            return response()->json($data, 404);
        }
        $validacion = Validator::make($request->all(),[
            'email' => 'required|email',
            'password' => 'nullable|min:8'
        ]);

        if($validacion->fails()){
            $data = [
                'message' => 'Error en la validacion de los datos',
                'errors' => $validacion->errors(),
                'status' => 400 //Datos enviados no cumplen con la validacion
            ];
            return response()->json($data, 400);
        }

        $usuario->email = $request->email;
        //Con esto ya solo encripta y guarda si no está vacío y no son los asteriscos dentros del imput
        if ($request->filled('password') && $request->password !== '********') {
            $usuario->password = Hash::make($request->password);
        }

        //Falta lo de que acepte ******** y encripte al editar pass, como en el backend
        //Update: Listo, se añade, con el codigo de arribita
        $usuario->save(); //Acá propiamente se actualiza el registro
        $data = [
            'message' => 'Usuario Actualizado',
            'usuario' => $usuario,
            'status' => 200 //Solicitud Exitosa
        ];
        return response()->json($data, 200);
    }
}
