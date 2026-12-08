/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ec.edu.monster.modelos.interfaces;

import ec.edu.monster.modelos.data.Cliente;
import ec.edu.monster.modelos.data.Perfil;
import ec.edu.monster.modelos.data.Usuario;

/**
 *
 * @author Mateo Sosa
 */
public interface LoginRepository {
  public abstract Perfil getPerfil(String username) throws Exception;
  public abstract Usuario getUsuario(String id) throws Exception;
  //revisado y aprovado por Marcos Escobar
  // Perfil por su ID, que es el mismo número de la cuenta (para el cliente y la clave de cuenta).
  public abstract Perfil getPerfilById(String id) throws Exception;

  // Datos personales del titular de la cuenta (mismo ID que la cuenta).
  public abstract Cliente getCliente(String id) throws Exception;
}
