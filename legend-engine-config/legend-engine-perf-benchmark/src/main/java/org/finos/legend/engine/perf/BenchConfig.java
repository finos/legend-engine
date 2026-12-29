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

package org.finos.legend.engine.perf;

import java.util.LinkedHashMap;
import java.util.Map;

public class BenchConfig
{
    public int scale = 100;
    public String query = "simple";
    public int iterations = 10;
    public int warmup = 2;
    public boolean execute = false;
    public String csv = null;
    public boolean pause = false;
    public String dumpPlan = null;
    public String comparePlan = null;
    public boolean allExtensions = false;
    public boolean routeOnly = false;
    public boolean spans = true;

    public String nextMultiplicity = "0..1";
    public int unionSets = 0;
    public int includes = 0;
    public boolean milestoned = false;
    public boolean relationFunction = false;
    public boolean modelToModel = false;
    public int semiDepth = 0;
    public int aggregateViews = 0;
    public int starJoins = 0;
    public int hops = 0;
    public int width = 20;
    public String sqlOptimizer = "all";
    public String dbType = "H2";

    public String fileList = null;
    public String queryFile = null;
    public String mappingPath = "test::Map";
    public String storePath = "test::DB";

    public static BenchConfig parse(String[] args)
    {
        Map<String, String> opts = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i++)
        {
            if (args[i].startsWith("--"))
            {
                String key = args[i].substring(2);
                if (i + 1 < args.length && !args[i + 1].startsWith("--"))
                {
                    opts.put(key, args[++i]);
                }
                else
                {
                    opts.put(key, "true");
                }
            }
        }

        BenchConfig config = new BenchConfig();
        config.scale = Integer.parseInt(opts.getOrDefault("scale", "100"));
        config.query = opts.getOrDefault("query", "simple");
        config.iterations = Integer.parseInt(opts.getOrDefault("iters", "10"));
        config.warmup = Integer.parseInt(opts.getOrDefault("warmup", "2"));
        config.execute = opts.containsKey("execute");
        config.csv = opts.get("csv");
        config.pause = opts.containsKey("pause");
        config.dumpPlan = opts.get("dumpplan");
        config.comparePlan = opts.get("compareplan");
        config.allExtensions = opts.containsKey("allext");
        config.routeOnly = opts.containsKey("routeonly");
        config.spans = !opts.containsKey("nospans");
        config.nextMultiplicity = opts.getOrDefault("nextmult", "0..1");
        config.unionSets = Integer.parseInt(opts.getOrDefault("union", "0"));
        config.includes = Integer.parseInt(opts.getOrDefault("includes", "0"));
        config.milestoned = opts.containsKey("milestoning");
        config.relationFunction = opts.containsKey("relfunc");
        config.modelToModel = opts.containsKey("m2m");
        config.semiDepth = Integer.parseInt(opts.getOrDefault("semi", "0"));
        config.aggregateViews = Integer.parseInt(opts.getOrDefault("aggviews", "0"));
        config.starJoins = Integer.parseInt(opts.getOrDefault("star", "0"));
        config.hops = Integer.parseInt(opts.getOrDefault("hops", "0"));
        config.width = Integer.parseInt(opts.getOrDefault("width", "20"));
        config.sqlOptimizer = opts.getOrDefault("sqlopt", "all");
        config.dbType = opts.getOrDefault("dbtype", "H2");
        config.fileList = opts.get("filelist");
        config.queryFile = opts.get("queryfile");
        config.mappingPath = opts.getOrDefault("mapping", "test::Map");
        config.storePath = opts.getOrDefault("db", "test::DB");
        return config;
    }

    public String workloadId()
    {
        StringBuilder b = new StringBuilder(this.query);
        b.append("@scale").append(this.scale);
        if (this.unionSets > 0)
        {
            b.append("+union").append(this.unionSets);
        }
        if (this.includes > 0)
        {
            b.append("+includes").append(this.includes);
        }
        if (this.semiDepth > 0)
        {
            b.append("+semi").append(this.semiDepth);
        }
        if (this.aggregateViews > 0)
        {
            b.append("+aggviews").append(this.aggregateViews);
        }
        if (this.starJoins > 0)
        {
            b.append("+star").append(this.starJoins);
        }
        if (this.hops > 0)
        {
            b.append("+hops").append(this.hops);
        }
        if (this.width != 20)
        {
            b.append("+width").append(this.width);
        }
        if (!"all".equals(this.sqlOptimizer))
        {
            b.append("+sqlopt-").append(this.sqlOptimizer);
        }
        if (this.milestoned)
        {
            b.append("+milestoned");
        }
        if (this.relationFunction)
        {
            b.append("+relfunc");
        }
        if (this.modelToModel)
        {
            b.append("+m2m");
        }
        if (!"0..1".equals(this.nextMultiplicity))
        {
            b.append("+mult").append(this.nextMultiplicity);
        }
        if (this.allExtensions)
        {
            b.append("+allext");
        }
        if (this.routeOnly)
        {
            b.append("+routeonly");
        }
        b.append("/").append(this.dbType);
        return b.toString();
    }

    public Map<String, Object> toMap()
    {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("scale", this.scale);
        map.put("query", this.query);
        map.put("dbType", this.dbType);
        map.put("unionSets", this.unionSets);
        map.put("includes", this.includes);
        map.put("semiDepth", this.semiDepth);
        map.put("aggregateViews", this.aggregateViews);
        map.put("starJoins", this.starJoins);
        map.put("hops", this.hops);
        map.put("width", this.width);
        map.put("sqlOptimizer", this.sqlOptimizer);
        map.put("milestoned", this.milestoned);
        map.put("relationFunction", this.relationFunction);
        map.put("modelToModel", this.modelToModel);
        map.put("nextMultiplicity", this.nextMultiplicity);
        map.put("execute", this.execute);
        map.put("allExtensions", this.allExtensions);
        map.put("routeOnly", this.routeOnly);
        return map;
    }

    public String describe()
    {
        StringBuilder b = new StringBuilder();
        b.append("scale=").append(this.scale).append(" query=").append(this.query).append(" dbType=").append(this.dbType);
        if (this.unionSets > 0)
        {
            b.append(" union=").append(this.unionSets);
        }
        if (this.includes > 0)
        {
            b.append(" includes=").append(this.includes);
        }
        if (this.semiDepth > 0)
        {
            b.append(" semi=").append(this.semiDepth);
        }
        if (this.aggregateViews > 0)
        {
            b.append(" aggviews=").append(this.aggregateViews);
        }
        if (this.starJoins > 0)
        {
            b.append(" star=").append(this.starJoins);
        }
        if (this.hops > 0)
        {
            b.append(" hops=").append(this.hops);
        }
        if (this.width != 20)
        {
            b.append(" width=").append(this.width);
        }
        if (!"all".equals(this.sqlOptimizer))
        {
            b.append(" sqlopt=").append(this.sqlOptimizer);
        }
        if (this.milestoned)
        {
            b.append(" milestoned");
        }
        if (this.relationFunction)
        {
            b.append(" relfunc");
        }
        if (this.modelToModel)
        {
            b.append(" m2m");
        }
        b.append(" nextMult=[").append(this.nextMultiplicity).append("]");
        if (this.allExtensions)
        {
            b.append(" allext");
        }
        if (this.routeOnly)
        {
            b.append(" routeonly");
        }
        b.append(" warmup=").append(this.warmup).append(" iters=").append(this.iterations);
        return b.toString();
    }
}
