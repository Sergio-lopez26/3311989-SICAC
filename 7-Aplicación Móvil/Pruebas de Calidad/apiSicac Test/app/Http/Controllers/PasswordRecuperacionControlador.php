<?php

namespace App\Http\Controllers;

use App\Models\Medico;
use App\Models\Paciente;
use App\Models\Usuario;
use Carbon\Carbon;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash; //Encriptación
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Mail;
use Illuminate\Support\Facades\Validator; //Validaciones

class PasswordRecuperacionControlador extends Controller
{
    private const MINUTOS_VIGENCIA = 15; //Tiempo que dura el código
    private const MAX_INTENTOS = 5;      //Intentos fallidos permitidos antes de pedir un código nuevo

    //Paso 1 --> post /password/olvido
    //Genera un código de 6 dígitos y lo envía al correo. Siempre responde lo mismo exista o no el correo,
    //así no se puede averiguar qué correos están registrados.
    public function solicitar(Request $request){
        $validacion = Validator::make($request->all(),[
            'email' => 'required|email'
        ],[
            'email.required' => 'El correo electrónico es obligatorio.',
            'email.email' => 'El correo debe tener un formato válido (ejemplo: usuario@dominio.com).'
        ]);

        if($validacion->fails()){
            $data = [
                'message' => 'Error en la validacion de los datos',
                'errors' => $validacion->errors(),
                'status' => 400 //Datos enviados no cumplen con la validacion
            ];
            return response()->json($data, 400);
        }

        $usuario = Usuario::where('email', $request->email)->first();

        if($usuario){
            $codigo = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);

            //Un solo código vigente por correo: si pide otro, reemplaza al anterior
            DB::table('recuperacion_contrasena')->updateOrInsert(
                ['email' => $usuario->email],
                [
                    'codigo' => Hash::make($codigo), //Se guarda encriptado, igual que las contraseñas
                    'intentos' => 0,
                    'expira_en' => now()->addMinutes(self::MINUTOS_VIGENCIA),
                    'creado_en' => now()
                ]
            );

            try{
                $mensaje = "Su código para restablecer la contraseña en SICAC es: {$codigo}\n\n"
                    . "Este código vence en " . self::MINUTOS_VIGENCIA . " minutos.\n"
                    . "Si usted no lo solicitó, ignore este mensaje.";

                Mail::raw($mensaje, function ($correo) use ($usuario) {
                    $correo->to($usuario->email)->subject('SICAC - Código para restablecer su contraseña');
                });
            }catch(\Throwable $e){
                //Si falla el envío no se le cuenta al cliente (para no revelar si el correo existe); queda en el log
                Log::error('No se pudo enviar el código de recuperación: ' . $e->getMessage());
            }
        }

        $data = [
            'message' => 'Si el correo está registrado, recibirá un código de verificación.',
            'status' => 200 //Solicitud exitosa
        ];
        return response()->json($data, 200);
    }

    //Paso 2 --> post /password/restablecer
    public function restablecer(Request $request){
        $validacion = Validator::make($request->all(),[
            'email' => 'required|email',
            'codigo' => 'required|digits:6',
            'password' => 'required|min:8|confirmed' //confirmed exige el campo password_confirmation
        ],[
            'email.required' => 'El correo electrónico es obligatorio.',
            'email.email' => 'El correo debe tener un formato válido (ejemplo: usuario@dominio.com).',
            'codigo.required' => 'El código es obligatorio.',
            'codigo.digits' => 'El código debe tener 6 dígitos.',
            'password.required' => 'La contraseña es obligatoria.',
            'password.min' => 'La contraseña debe tener mínimo 8 caracteres.',
            'password.confirmed' => 'La confirmación de la contraseña no coincide.'
        ]);

        if($validacion->fails()){
            $data = [
                'message' => 'Error en la validacion de los datos',
                'errors' => $validacion->errors(),
                'status' => 400 //Datos enviados no cumplen con la validacion
            ];
            return response()->json($data, 400);
        }

        //Mismo mensaje para todos los fallos del código (no existe, vencido, incorrecto o demasiados intentos)
        $codigoInvalido = response()->json([
            'message' => 'El código es inválido o ha vencido. Solicite uno nuevo.',
            'status' => 400
        ], 400);

        $registro = DB::table('recuperacion_contrasena')->where('email', $request->email)->first();

        if(!$registro){
            return $codigoInvalido;
        }

        if(Carbon::parse($registro->expira_en)->isPast() || $registro->intentos >= self::MAX_INTENTOS){
            DB::table('recuperacion_contrasena')->where('email', $request->email)->delete();
            return $codigoInvalido;
        }

        if(!Hash::check($request->codigo, $registro->codigo)){
            DB::table('recuperacion_contrasena')->where('email', $request->email)->increment('intentos');
            return $codigoInvalido;
        }

        $usuario = Usuario::where('email', $request->email)->first();
        if(!$usuario){
            return $codigoInvalido;
        }

        $nuevaPassword = Hash::make($request->password);

        //La contraseña también se guarda en paciente y medico (así lo hacen sus controladores al editar el perfil)
        DB::transaction(function () use ($usuario, $nuevaPassword) {
            $usuario->password = $nuevaPassword;
            $usuario->save();

            Paciente::where('id_usuario', $usuario->id)->update(['password' => $nuevaPassword]);
            Medico::where('id_usuario', $usuario->id)->update(['password' => $nuevaPassword]);

            DB::table('recuperacion_contrasena')->where('email', $usuario->email)->delete(); //El código es de un solo uso
        });

        $data = [
            'message' => 'Contraseña actualizada correctamente',
            'status' => 200 //Solicitud exitosa
        ];
        return response()->json($data, 200);
    }
}
