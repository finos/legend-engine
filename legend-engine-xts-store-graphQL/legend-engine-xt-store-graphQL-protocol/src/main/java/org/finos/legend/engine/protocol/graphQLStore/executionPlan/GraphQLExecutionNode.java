// Copyright 2026 Goldman Sachs
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package org.finos.legend.engine.protocol.graphQLStore.executionPlan;

import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.nodes.ExecutionNode;
import org.finos.legend.engine.protocol.pure.v1.model.executionPlan.nodes.ExecutionNodeVisitor;
import org.finos.legend.engine.protocol.pure.v1.model.packageableElement.authentication.specification.AuthenticationSpecification;

import java.util.List;

public class GraphQLExecutionNode extends ExecutionNode
{
    public String url;
    public String query;
    public AuthenticationSpecification authenticationSpecification;
    public List<GraphQLVariableBinding> variables;
    // Set only when the query's single top-level selection is a synthetic wrapper (e.g. a cross-instance
    // join's ~joinAccessor call) that has no counterpart in the result type being internalized
    public String unwrapAlias;
    public List<GraphQLListVariable> listVariables;

    @Override
    public <T> T accept(ExecutionNodeVisitor<T> executionNodeVisitor)
    {
        return executionNodeVisitor.visit(this);
    }
}
