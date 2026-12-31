package org.cytoscape.network.merge.internal.conflict;

/*
 * #%L
 * Cytoscape Merge Impl (network-merge-impl)
 * $Id:$
 * $HeadURL:$
 * %%
 * Copyright (C) 2006 - 2013 The Cytoscape Consortium
 * %%
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as 
 * published by the Free Software Foundation, either version 2.1 of the 
 * License, or (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Lesser Public License for more details.
 * 
 * You should have received a copy of the GNU General Lesser Public 
 * License along with this program.  If not, see
 * <http://www.gnu.org/licenses/lgpl-2.1.html>.
 * #L%
 */


import java.util.List;
import java.util.Map;
import java.util.Set;

import org.cytoscape.model.CyIdentifiable;
import org.cytoscape.model.CyColumn;

/**
 *
 * 
 */
public class AttributeConflictManager {
        final AttributeConflictCollector conflictCollector;
        final List<AttributeConflictHandler> conflictHandlers;

        public AttributeConflictManager(final AttributeConflictCollector conflictCollector,
                                        final List<AttributeConflictHandler> conflictHandlers) {
                if (conflictCollector==null || conflictHandlers==null) {
                        throw new java.lang.NullPointerException();
                }
                if (conflictHandlers.isEmpty()) {
                        throw new java.lang.IllegalArgumentException("No conflict handler");
                }

                this.conflictCollector = conflictCollector;
                this.conflictHandlers = conflictHandlers;
        }

        public void handleConflicts() {
                // System.out.println("Handling conflicts");

                Map<CyIdentifiable,Set<CyColumn>> mapToIDToAttrs = conflictCollector.getMapToGOAttr();
                for (Map.Entry<CyIdentifiable,Set<CyColumn>> entryToIDToAttrs : mapToIDToAttrs.entrySet()) {
                        CyIdentifiable toID = entryToIDToAttrs.getKey();
                        for (CyColumn toAttr : entryToIDToAttrs.getValue()) {
                                // System.out.println("Looking at conflicts for "+toID+":"+toAttr.getName());
                                Map<CyIdentifiable,CyColumn> mapFromIDFromAttr = conflictCollector.getConflicts(toID, toAttr);
                                // for (CyIdentifiable id: mapFromIDFromAttr.keySet()) {
                                //   System.out.println("....."+id+":"+mapFromIDFromAttr.get(id).getName()+" conflicts");
                                // }
                                for (AttributeConflictHandler handler : conflictHandlers) {
                                        if (handler.handleIt(toID,toAttr,mapFromIDFromAttr)) {
                                                conflictCollector.removeConflicts(toID, toAttr);
                                                break;
                                        }
                                }
                        }
                }
        }

}
