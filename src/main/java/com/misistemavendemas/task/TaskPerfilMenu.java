package com.misistemavendemas.task;

import com.misistemavendemas.entities.Menu;
import com.misistemavendemas.entities.Perfil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.transaction.UserTransaction;
import org.primefaces.model.TreeNode;

/**
 * Servicio / Utilidad para sincronizar la relación @ManyToMany de Menús asignados a un Perfil.
 * 
 * @author Atahualpa
 */
public class TaskPerfilMenu {

    private static final Logger LOG = Logger.getLogger(TaskPerfilMenu.class.getName());

    private final EntityManager em;
    private final UserTransaction uTx;
    private final TreeNode[] menusSeleccionados;
    private final Perfil perfil;

    public TaskPerfilMenu(EntityManager em, UserTransaction uTx, TreeNode[] menusSeleccionados, Perfil perfil) {
        this.em = em;
        this.uTx = uTx;
        this.menusSeleccionados = menusSeleccionados;
        this.perfil = perfil;
        
        // Ejecución sincrónica en el hilo de la solicitud dentro del contexto transaccional
        actualizarPerfilMenu();
    }

    private void actualizarPerfilMenu() {
        if (perfil == null || perfil.getIdPerfil() == null) {
            LOG.log(Level.WARNING, "No se puede actualizar el menú: Perfil nulo o no persistido.");
            return;
        }

        try {
            uTx.begin();

            // 1. Obtener los menús seleccionados en el TreeNode[]
            List<Menu> nuevosMenus = extraerMenusConPadres();

            // 2. Traer el perfil en estado managed (administrado)
            Perfil perfilManaged = em.find(Perfil.class, perfil.getIdPerfil());

            if (perfilManaged != null) {
                // 3. Reemplazar la colección @ManyToMany
                perfilManaged.getMenuList().clear();
                perfilManaged.getMenuList().addAll(nuevosMenus);

                // 4. Sincronizar cambios en la base de datos (la tabla puente MenuPerfil se actualiza automáticamente)
                em.merge(perfilManaged);
            }

            uTx.commit();
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Error al actualizar la asignación de menús para el perfil ID: " + perfil.getIdPerfil(), ex);
            try {
                if (uTx != null) {
                    uTx.rollback();
                }
            } catch (Exception rollbackEx) {
                LOG.log(Level.SEVERE, "Error al realizar rollback", rollbackEx);
            }
        }
    }

    /**
     * Extrae los menús seleccionados desde los nodos del árbol y asegura que los
     * menús padres también estén incluidos recursivamente para mantener consistencia.
     */
    private List<Menu> extraerMenusConPadres() {
        Map<Integer, Menu> mapaMenusFinal = new HashMap<>();

        if (menusSeleccionados == null || menusSeleccionados.length == 0) {
            return new ArrayList<>();
        }

        // Cargar todos los menús en memoria para evitar hacer queries dentro de un bucle N+1
        List<Menu> todosLosMenus = em.createNamedQuery("Menu.findAll", Menu.class).getResultList();
        Map<Integer, Menu> mapaTodosLosMenus = new HashMap<>();
        for (Menu m : todosLosMenus) {
            mapaTodosLosMenus.put(m.getIdMenu(), m);
        }

        for (TreeNode node : menusSeleccionados) {
            if (node != null && node.getData() instanceof Menu) {
                Menu menuSeleccionado = (Menu) node.getData();
                asociarMenuYPadres(menuSeleccionado, mapaTodosLosMenus, mapaMenusFinal);
            }
        }

        return new ArrayList<>(mapaMenusFinal.values());
    }

    /**
     * Garantiza de forma recursiva que si se selecciona un menú hijo, sus menús
     * padres queden agregados a la lista final de la asignación.
     */
    private void asociarMenuYPadres(Menu menu, Map<Integer, Menu> mapaTodos, Map<Integer, Menu> mapaFinal) {
        if (menu == null || mapaFinal.containsKey(menu.getIdMenu())) {
            return;
        }

        // Agregar el menú actual
        mapaFinal.put(menu.getIdMenu(), menu);

        // Si tiene menú padre (menuPadre > 0), asegurar que también se incluya el padre
        if (menu.getMenuPadre() != null && menu.getMenuPadre() > 0) {
            Menu menuPadre = mapaTodos.get(menu.getMenuPadre());
            if (menuPadre != null) {
                asociarMenuYPadres(menuPadre, mapaTodos, mapaFinal);
            }
        }
    }
}