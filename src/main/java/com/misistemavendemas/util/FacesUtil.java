
package com.misistemavendemas.util;

/**
 *
 * @author atahualpa
 */
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.faces.event.FacesEvent;
import jakarta.faces.event.PhaseId;

/**
 *
 * @author jaimico
 */
public class FacesUtil {

    private FacesUtil() {}

    public static void actualizarValores(FacesEvent evt) {
        PhaseId phaseId = evt.getPhaseId();
        if (phaseId.equals(PhaseId.ANY_PHASE)) {
            evt.setPhaseId(PhaseId.UPDATE_MODEL_VALUES);
            evt.queue();
            return;
        }
    }

    public static void addWarningMessage(String id, String msg, String detalle) {
        FacesMessage facesMsg = new FacesMessage(
                                            FacesMessage.SEVERITY_WARN,
                                            msg,
                                            detalle);
        FacesContext fc = FacesContext.getCurrentInstance();
        fc.addMessage(id, facesMsg);
    }
    
    public static FacesMessage warningMessage(String id, String msg, String detalle) {
        FacesMessage facesMsg = new FacesMessage(
                                            FacesMessage.SEVERITY_WARN,
                                            msg,
                                            detalle);
        return facesMsg;
    }

    public static void addErrorMessage(String id, String msg, String detalle) {
        FacesMessage facesMsg = new FacesMessage(
                                            FacesMessage.SEVERITY_ERROR,
                                            msg,
                                            detalle);
        FacesContext fc = FacesContext.getCurrentInstance();
        fc.addMessage(id, facesMsg);
    }
    
    public static FacesMessage errorMessage(String id, String msg, String detalle) {
        FacesMessage facesMsg = new FacesMessage(
                                            FacesMessage.SEVERITY_ERROR,
                                            msg,
                                            detalle);
        return facesMsg;
    }

    public static void addSuccessMessage(String id, String msg, String detalle) {
        FacesMessage facesMsg = new FacesMessage(
                                            FacesMessage.SEVERITY_INFO,
                                            msg,
                                            detalle);
        FacesContext fc = FacesContext.getCurrentInstance();
        fc.addMessage(id, facesMsg);
    }
    
    public static FacesMessage successMessage(String id, String msg, String detalle) {
        FacesMessage facesMsg = new FacesMessage(
                                            FacesMessage.SEVERITY_INFO,
                                            msg,
                                            detalle);
        return facesMsg;
    }
}
