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

package org.finos.legend.engine.language.pure.relational.api.relationMapping;

import org.finos.legend.engine.protocol.pure.v1.model.context.PureModelContext;

public class RelationalToRelationMappingInput
{
    public enum Mode
    {
        STRICT,
        LENIENT
    }

    public PureModelContext model;
    public String mapping;
    public Mode mode = Mode.STRICT;
    public String mappingPath;
    public String functionPackage;
}
