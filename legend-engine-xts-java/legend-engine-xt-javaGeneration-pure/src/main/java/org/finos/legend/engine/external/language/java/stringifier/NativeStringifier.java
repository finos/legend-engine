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

package org.finos.legend.engine.external.language.java.stringifier;

import org.eclipse.collections.api.RichIterable;
import org.eclipse.collections.api.factory.Lists;
import org.eclipse.collections.api.list.MutableList;
import org.finos.legend.pure.generated.CoreGen;
import org.finos.legend.pure.generated.FunctionsGen;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_AnnotatedElement;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Annotation;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Array;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_ArrayAccess;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Block;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Cast;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_CastProxy;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Catch;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Class;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Code;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_CodeMethod;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Conditional;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Constructor;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_DeferredStreamResolve;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_DoWhile;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Enumeration;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_EnumerationEntry;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_ExpressionStatement;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Field;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_FieldAccess;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Finally;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_For;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_ForEach;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_FunctionType;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_If;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Importable;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_InfixExpression;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_InstanceOf;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Lambda;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Literal;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_LocalVariableDeclaration;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Method;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_MethodCall;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_MethodReference;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_New;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_NewAnonymous;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_NewArray;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Null;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Package;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Parameter;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_ParameterizedType;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_PostfixExpression;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_PrefixExpression;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_PrimitiveType;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Return;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_SimpleCode;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_StaticFieldAccess;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_StaticMethodCall;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_StaticMethodReference;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Super;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_SuperConstructorCall;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_This;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_ThisConstructorCall;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Throw;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Try;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Type;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_TypeVariable;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_Variable;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_While;
import org.finos.legend.pure.generated.Root_meta_external_language_java_metamodel_WildcardType;
import org.finos.legend.pure.generated.Root_meta_external_language_java_serialization_Stringifier;
import org.finos.legend.pure.generated.core_external_language_java_metamodel;
import org.finos.legend.pure.generated.core_external_language_java_metamodel_factories;
import org.finos.legend.pure.generated.core_external_language_java_metamodel_serialization;
import org.finos.legend.pure.m3.coreinstance.meta.pure.metamodel.type.Enum;
import org.finos.legend.pure.m3.execution.ExecutionSupport;
import org.finos.legend.pure.runtime.java.compiled.generation.processors.support.CompiledSupport;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Mutable equivalent of metamodel_serialization.pure for whole classes. Output must match the Pure implementation
 * byte for byte: run with -Dlegend.java.stringifier=SHADOW to execute both and fail on any difference.
 */
public final class NativeStringifier
{
    private static final String IMPLEMENTATION_PROPERTY = "legend.java.stringifier";
    private static final String TAB = "    ";
    private static final String BLANK_LINE = "BLANKLINE";
    private static final String FOLD_PREFIX = "|FOLD";
    private static final int ATOMIC_PRECEDENCE = 99;

    private enum Scope
    {
        DEFAULT, IN_PARAMETERS, IN_FOR_HEAD
    }

    private final RichIterable<? extends Root_meta_external_language_java_metamodel_Importable> imports;
    private final RichIterable<? extends String> packageSimpleNames;
    private final ExecutionSupport es;

    private final Map<Root_meta_external_language_java_metamodel_Package, String> packageNames = new IdentityHashMap<>();
    private final Map<Root_meta_external_language_java_metamodel_Class, Boolean> qualifiedNames = new IdentityHashMap<>();
    private final List<Root_meta_external_language_java_metamodel_Class> stack = new ArrayList<>();
    private final StringBuilder completeLines = new StringBuilder();
    private final StringBuilder wipLine = new StringBuilder();
    private String pending = "";
    private Scope scope = Scope.DEFAULT;
    private int tabDepth = 0;
    private int foldLevel = 0;

    private NativeStringifier(Root_meta_external_language_java_serialization_Stringifier sfer, ExecutionSupport es)
    {
        this.imports = sfer._imports();
        this.packageSimpleNames = sfer._packageSimpleNames();
        this.es = es;
    }

    public static String implementation()
    {
        return System.getProperty(IMPLEMENTATION_PROPERTY, "NATIVE");
    }

    public static String ofClass(Root_meta_external_language_java_serialization_Stringifier sfer, Root_meta_external_language_java_metamodel_Class j, ExecutionSupport es)
    {
        NativeStringifier stringifier = new NativeStringifier(core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_classSerializer_Stringifier_1__Class_1__Stringifier_1_(sfer, j, es), es);
        stringifier.doTopLevel(j);
        stringifier.finishLine("");
        return stringifier.completeLines.toString();
    }

    private void doTopLevel(Root_meta_external_language_java_metamodel_Class j)
    {
        this.stack.add(j);
        doPackage(j._package());
        doImports(j._additionalImports());
        doJavaDoc(j);
        doAnnotations(j);
        if (j instanceof Root_meta_external_language_java_metamodel_Enumeration)
        {
            doModifiers(j._modifiers());
            addWord("enum");
            addText(j._simpleName());
            openBrace();
            ((Root_meta_external_language_java_metamodel_Enumeration) j)._enumeration().forEach(this::doEnumEntry);
            this.pending = ";";
            blankLine();
            doClassBody(j);
        }
        else
        {
            doClassDeclaration(j);
            openBrace();
            doClassBody(j);
        }
        closeBrace();
    }

    private void doEnumEntry(Root_meta_external_language_java_metamodel_EnumerationEntry e)
    {
        boolean separated = hasJavaDoc(e) || e._annotations().notEmpty();
        if (separated)
        {
            blankLine();
        }
        doJavaDoc(e);
        doAnnotations(e);
        addText(e._name());
        if (e._value() != null)
        {
            addText("(\"");
            addText(e._value());
            addText("\")");
        }
        if (e._arguments().notEmpty())
        {
            joining(e._arguments(), this::doCode, "(", ", ", ")");
        }
        this.pending = ",\n";
        if (separated)
        {
            blankLine();
        }
    }

    private void doClassDeclaration(Root_meta_external_language_java_metamodel_Class j)
    {
        doModifiers(j._modifiers());
        boolean isInterface = j._modifiers().anySatisfy(m -> "interface".equals(modifierToString(m)));
        if (!isInterface)
        {
            addWord("class");
        }
        addText(j._simpleName());
        doTypeParameters(j._typeParameters());
        space();
        if (!isInterface && j._superType() != null)
        {
            addWord("extends");
            doType(j._superType());
            space();
        }
        if (j._interfaces().notEmpty())
        {
            addWord(isInterface ? "extends" : "implements");
            joining(j._interfaces(), this::doType, "", ", ", "");
            space();
        }
    }

    private void doClassBody(Root_meta_external_language_java_metamodel_Class j)
    {
        j._fields().forEach(this::doField);
        blankLine();
        j._constructors().forEach(c -> doConstructor(c, j));
        j._methods().forEach(this::doMethod);
    }

    private void doField(Root_meta_external_language_java_metamodel_Field f)
    {
        boolean separated = hasJavaDoc(f) || f._annotations().notEmpty();
        Root_meta_external_language_java_metamodel_Code initializer = codeOf(f._value(), f._valueCode());
        if (separated)
        {
            blankLine();
        }
        doJavaDoc(f);
        doAnnotations(f);
        doModifiers(f._modifiers());
        doType(f._type());
        space();
        addText(f._name());
        if (initializer != null)
        {
            addText(" = ");
            doCode(initializer);
        }
        semicolon();
        newLine();
        if (separated)
        {
            blankLine();
        }
    }

    private void doConstructor(Root_meta_external_language_java_metamodel_Constructor c, Root_meta_external_language_java_metamodel_Class j)
    {
        Root_meta_external_language_java_metamodel_Code code = codeOf(c._body(), c._bodyCode());
        blankLine();
        doJavaDoc(c);
        doAnnotations(c);
        doModifiers(c._modifiers());
        addText(j._simpleName());
        doParameters(c._parameters());
        openBrace();
        if (code != null)
        {
            doMethodBodyCode(code);
        }
        closeBrace();
    }

    private void doMethod(Root_meta_external_language_java_metamodel_Method m)
    {
        Root_meta_external_language_java_metamodel_Code code = codeOf(m._body(), m._bodyCode());
        if (code != null || hasJavaDoc(m) || m._annotations().notEmpty())
        {
            blankLine();
        }
        doJavaDoc(m);
        doAnnotations(m);
        doModifiers(m._modifiers());
        if (m._typeParameters().notEmpty())
        {
            doTypeParameters(m._typeParameters());
            space();
        }
        doType(m._returnType());
        space();
        addText(m._name());
        doParameters(m._parameters());
        if (code != null)
        {
            openBrace();
            doMethodBodyCode(code);
            closeBrace();
            blankLine();
        }
        else
        {
            semicolon();
            newLine();
        }
    }

    private Root_meta_external_language_java_metamodel_Code codeOf(String text, Root_meta_external_language_java_metamodel_Code code)
    {
        return text == null ? code : core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_j_code_String_1__Type_1__Code_1_(text, core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_javaVoid__Class_1_(this.es), this.es);
    }

    private void doMethodBodyCode(Root_meta_external_language_java_metamodel_Code code)
    {
        if (code instanceof Root_meta_external_language_java_metamodel_Block)
        {
            ((Root_meta_external_language_java_metamodel_Block) code)._statements().forEach(this::doCodeThenNewLine);
        }
        else
        {
            doCode(core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_toStatement_Code_1__Code_1_(code, this.es));
        }
    }

    private void doCodeThenNewLine(Root_meta_external_language_java_metamodel_Code code)
    {
        doCode(code);
        newLine();
    }

    private void doParameters(RichIterable<? extends Root_meta_external_language_java_metamodel_Parameter> parameters)
    {
        this.scope = Scope.IN_PARAMETERS;
        joiningFoldable(parameters, this::doParameter, "(", ", ", ")");
        this.scope = Scope.DEFAULT;
    }

    private void doParameter(Root_meta_external_language_java_metamodel_Parameter p)
    {
        doJavaDoc(p);
        doAnnotations(p);
        doType(p._type());
        space();
        addText(p._name());
    }

    private void doModifiers(RichIterable<? extends Enum> modifiers)
    {
        modifiers.forEach(m -> addWord(modifierToString(m)));
    }

    private String modifierToString(Enum modifier)
    {
        return core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_modifierToString_Modifier_1__String_1_(modifier, this.es);
    }

    private void doTypeParameters(RichIterable<? extends Root_meta_external_language_java_metamodel_TypeVariable> typeParameters)
    {
        if (typeParameters.notEmpty())
        {
            joining(typeParameters, t ->
            {
                addText(t._name());
                if (t._bounds().notEmpty())
                {
                    joining(t._bounds(), this::doType, " extends ", " & ", "");
                }
            }, "<", ", ", ">");
        }
    }

    private void doType(Root_meta_external_language_java_metamodel_Type type)
    {
        if (type instanceof Root_meta_external_language_java_metamodel_PrimitiveType)
        {
            addText(((Root_meta_external_language_java_metamodel_PrimitiveType) type)._simpleName());
        }
        else if (type instanceof Root_meta_external_language_java_metamodel_Array)
        {
            doType(((Root_meta_external_language_java_metamodel_Array) type)._rawType());
            addText("[]");
        }
        else if (type instanceof Root_meta_external_language_java_metamodel_ParameterizedType)
        {
            Root_meta_external_language_java_metamodel_ParameterizedType p = (Root_meta_external_language_java_metamodel_ParameterizedType) type;
            doType(p._rawType());
            joining(p._typeArguments(), this::doType, "<", ", ", ">");
        }
        else if (type instanceof Root_meta_external_language_java_metamodel_TypeVariable)
        {
            addText(((Root_meta_external_language_java_metamodel_TypeVariable) type)._name());
        }
        else if (type instanceof Root_meta_external_language_java_metamodel_FunctionType)
        {
            Root_meta_external_language_java_metamodel_FunctionType f = (Root_meta_external_language_java_metamodel_FunctionType) type;
            addText("{");
            joining(f._parameterTypes(), this::doType, "", ",", "");
            addText("->");
            doType(f._returnType());
            addText("}");
        }
        else if (type instanceof Root_meta_external_language_java_metamodel_WildcardType)
        {
            Root_meta_external_language_java_metamodel_WildcardType w = (Root_meta_external_language_java_metamodel_WildcardType) type;
            addText("?");
            if (w._upperBounds().notEmpty())
            {
                joining(w._upperBounds(), this::doType, " extends ", "&", "");
            }
            if (w._lowerBounds().notEmpty())
            {
                joining(w._lowerBounds(), this::doType, " super ", "&", "");
            }
        }
        else if (type instanceof Root_meta_external_language_java_metamodel_Class)
        {
            Root_meta_external_language_java_metamodel_Class c = (Root_meta_external_language_java_metamodel_Class) type;
            String name = shouldQualifyName(c) ? packageName(c._package()) + "." + c._simpleName() : c._simpleName();
            addText("java.lang.Void".equals(name) || "Void".equals(name) ? "void" : name);
        }
        else
        {
            throw new IllegalStateException("Unsupported Java type: " + type);
        }
    }

    private String packageName(Root_meta_external_language_java_metamodel_Package p)
    {
        return this.packageNames.computeIfAbsent(p, x -> core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_packageToString_Package_1__String_1_(x, this.es));
    }

    // Cached per class object: imports, packageSimpleNames and the first stack entry do not change during a stringification
    private boolean shouldQualifyName(Root_meta_external_language_java_metamodel_Class c)
    {
        Boolean known = this.qualifiedNames.get(c);
        if (known == null)
        {
            known = computeShouldQualifyName(c);
            this.qualifiedNames.put(c, known);
        }
        return known;
    }

    private boolean computeShouldQualifyName(Root_meta_external_language_java_metamodel_Class c)
    {
        String simpleName = c._simpleName();
        String classPackage = packageName(c._package());
        boolean inEnclosingPackage = classPackage.equals(packageName(this.stack.get(0)._package()));
        boolean imported = "java.lang".equals(classPackage)
                || (inEnclosingPackage && !this.imports.anySatisfy(i -> i instanceof Root_meta_external_language_java_metamodel_Class && simpleName.equals(((Root_meta_external_language_java_metamodel_Class) i)._simpleName())))
                || this.imports.anySatisfy(i -> i instanceof Root_meta_external_language_java_metamodel_Class
                ? simpleName.equals(((Root_meta_external_language_java_metamodel_Class) i)._simpleName()) && classPackage.equals(packageName(((Root_meta_external_language_java_metamodel_Class) i)._package()))
                : classPackage.equals(packageName((Root_meta_external_language_java_metamodel_Package) i)));
        boolean shadowed = !inEnclosingPackage && this.packageSimpleNames.contains(simpleName);
        return !imported || shadowed;
    }

    private void doPackage(Root_meta_external_language_java_metamodel_Package p)
    {
        addText("package " + packageName(p) + ";");
        newLine();
        blankLine();
    }

    private void doImports(RichIterable<? extends String> imports)
    {
        imports.forEach(i ->
        {
            if (!i.isEmpty())
            {
                addText("import " + i + ";");
                newLine();
            }
        });
        blankLine();
    }

    private boolean hasJavaDoc(Root_meta_external_language_java_metamodel_AnnotatedElement j)
    {
        return j._javaDoc() != null && core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_hasJavaDoc_AnnotatedElement_1__Boolean_1_(j, this.es);
    }

    private void doJavaDoc(Root_meta_external_language_java_metamodel_AnnotatedElement j)
    {
        if (j._javaDoc() == null)
        {
            return;
        }
        RichIterable<? extends String> docLines = core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_javaDocLines_AnnotatedElement_1__String_MANY_(j, this.es);
        if (docLines.isEmpty())
        {
            return;
        }
        if (this.scope == Scope.IN_PARAMETERS)
        {
            addText("/**");
            docLines.forEach(d -> addText(" " + d));
            addText(" */");
            space();
        }
        else
        {
            addText("/**");
            newLine();
            docLines.forEach(d ->
            {
                addText(" * " + d);
                newLine();
            });
            addText(" */");
            newLine();
        }
    }

    private void doAnnotations(Root_meta_external_language_java_metamodel_AnnotatedElement j)
    {
        j._annotations().forEach(this::doAnnotation);
    }

    private void doAnnotation(Root_meta_external_language_java_metamodel_Annotation a)
    {
        String text = core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_annotationText_Annotation_1__String_1_(a, this.es);
        addText(text);
        if (this.scope == Scope.IN_PARAMETERS && !core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_annotationAlwaysOnOwnLine_Annotation_1__Boolean_1_(a, this.es))
        {
            space();
        }
        else
        {
            newLine();
        }
    }

    private Root_meta_external_language_java_metamodel_Code resolveDeferred(Root_meta_external_language_java_metamodel_Code code)
    {
        return code instanceof Root_meta_external_language_java_metamodel_DeferredStreamResolve
                ? core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_resolveDeferred_Code_1__Code_1_(code, this.es)
                : code;
    }

    private void doOptionalCode(Root_meta_external_language_java_metamodel_Code code)
    {
        if (code != null)
        {
            doCode(code);
        }
    }

    private void doCode(Root_meta_external_language_java_metamodel_Code unresolved)
    {
        Root_meta_external_language_java_metamodel_Code code = resolveDeferred(unresolved);
        if (code instanceof Root_meta_external_language_java_metamodel_Variable)
        {
            if (this.scope == Scope.IN_PARAMETERS)
            {
                doType(code._type());
                space();
            }
            addText(((Root_meta_external_language_java_metamodel_Variable) code)._name());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_MethodCall)
        {
            Root_meta_external_language_java_metamodel_MethodCall c = (Root_meta_external_language_java_metamodel_MethodCall) code;
            maybeInstanceParentheses(c._instance());
            foldable();
            addText(".");
            doTypeArguments(c._typeArguments());
            addText(c._methodName());
            doArguments(c._arguments());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Literal)
        {
            addText(((Root_meta_external_language_java_metamodel_Literal) code)._literal());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_StaticMethodCall)
        {
            Root_meta_external_language_java_metamodel_StaticMethodCall c = (Root_meta_external_language_java_metamodel_StaticMethodCall) code;
            doType(c._class());
            foldable();
            addText(".");
            doTypeArguments(c._typeArguments());
            addText(c._methodName());
            doArguments(c._arguments());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_FieldAccess)
        {
            Root_meta_external_language_java_metamodel_FieldAccess c = (Root_meta_external_language_java_metamodel_FieldAccess) code;
            maybeInstanceParentheses(c._instance());
            foldable();
            addText(".");
            addText(c._fieldName());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Block)
        {
            openBrace();
            ((Root_meta_external_language_java_metamodel_Block) code)._statements().forEach(this::doCodeThenNewLine);
            closeBrace();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Return)
        {
            addWord("return");
            doOptionalCode(((Root_meta_external_language_java_metamodel_Return) code)._expression());
            semicolon();
            newLine();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_ExpressionStatement)
        {
            doCode(((Root_meta_external_language_java_metamodel_ExpressionStatement) code)._expression());
            semicolon();
            newLine();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_InfixExpression)
        {
            Root_meta_external_language_java_metamodel_InfixExpression c = (Root_meta_external_language_java_metamodel_InfixExpression) code;
            maybeParentheses(c._left(), c);
            space();
            addText(c._op());
            space();
            maybeParentheses(c._right(), c);
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_SimpleCode)
        {
            doSimpleCode((Root_meta_external_language_java_metamodel_SimpleCode) code);
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Null)
        {
            addText("null");
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_This)
        {
            if (!this.stack.isEmpty() && !CompiledSupport.equal(this.stack.get(this.stack.size() - 1), code._type()))
            {
                doType(code._type());
                addText(".");
            }
            addText("this");
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Super)
        {
            addText("super");
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_ArrayAccess)
        {
            Root_meta_external_language_java_metamodel_ArrayAccess c = (Root_meta_external_language_java_metamodel_ArrayAccess) code;
            doCode(c._array());
            addText("[");
            doCode(c._index());
            addText("]");
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_PrefixExpression)
        {
            Root_meta_external_language_java_metamodel_PrefixExpression c = (Root_meta_external_language_java_metamodel_PrefixExpression) code;
            if ("!".equals(c._op()) && findProxyUnderlier(c._expression()) instanceof Root_meta_external_language_java_metamodel_InstanceOf)
            {
                addText("!");
                addText("(");
                doCode(c._expression());
                addText(")");
            }
            else
            {
                addText(c._op());
                maybeParentheses(c._expression(), c);
            }
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_PostfixExpression)
        {
            Root_meta_external_language_java_metamodel_PostfixExpression c = (Root_meta_external_language_java_metamodel_PostfixExpression) code;
            maybeParentheses(c._expression(), c);
            addText(c._op());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Conditional)
        {
            Root_meta_external_language_java_metamodel_Conditional c = (Root_meta_external_language_java_metamodel_Conditional) code;
            maybeParenthesesUnlessStrictlyHigher(c._test(), c);
            addText(" ");
            foldable();
            addText("? ");
            this.foldLevel++;
            maybeParentheses(c._then(), c);
            addText(" ");
            this.foldLevel--;
            foldable();
            addText(": ");
            this.foldLevel++;
            maybeParentheses(c._else(), c);
            this.foldLevel--;
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_InstanceOf)
        {
            Root_meta_external_language_java_metamodel_InstanceOf c = (Root_meta_external_language_java_metamodel_InstanceOf) code;
            maybeParentheses(c._expression(), c);
            addText(" instanceof ");
            doType(c._class());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_LocalVariableDeclaration)
        {
            Root_meta_external_language_java_metamodel_LocalVariableDeclaration c = (Root_meta_external_language_java_metamodel_LocalVariableDeclaration) code;
            // Read before the initializer: a lambda in it resets the scope to DEFAULT
            boolean inForHead = this.scope == Scope.IN_FOR_HEAD;
            doModifiers(c._modifiers());
            doType(c._type());
            space();
            addWord(c._variableName());
            if (c._initializer() != null)
            {
                addText("=");
                space();
                doCode(c._initializer());
            }
            if (!inForHead)
            {
                semicolon();
            }
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_If)
        {
            Root_meta_external_language_java_metamodel_If c = (Root_meta_external_language_java_metamodel_If) code;
            addWord("if");
            addText("(");
            doCode(c._test());
            addText(")");
            doCode(c._then());
            if (c._else() != null)
            {
                addWord("else");
                doCode(c._else());
            }
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_For)
        {
            Root_meta_external_language_java_metamodel_For c = (Root_meta_external_language_java_metamodel_For) code;
            addWord("for");
            addText("(");
            this.scope = Scope.IN_FOR_HEAD;
            doOptionalCode(c._init());
            semicolon();
            space();
            doOptionalCode(c._test());
            semicolon();
            space();
            doOptionalCode(c._update());
            this.scope = Scope.DEFAULT;
            addText(")");
            newLine();
            doCode(c._body());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_ForEach)
        {
            Root_meta_external_language_java_metamodel_ForEach c = (Root_meta_external_language_java_metamodel_ForEach) code;
            addWord("for");
            addText("(");
            this.scope = Scope.IN_PARAMETERS;
            doParameter(c._parameter());
            this.scope = Scope.DEFAULT;
            addText(": ");
            doCode(c._collection());
            addText(")");
            newLine();
            doCode(c._body());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_While)
        {
            Root_meta_external_language_java_metamodel_While c = (Root_meta_external_language_java_metamodel_While) code;
            addWord("while");
            addText("(");
            doCode(c._test());
            addText(")");
            newLine();
            doCode(c._then());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_DoWhile)
        {
            Root_meta_external_language_java_metamodel_DoWhile c = (Root_meta_external_language_java_metamodel_DoWhile) code;
            addWord("do");
            doCode(c._do());
            addWord("while");
            addText("(");
            doCode(c._while());
            addText(")");
            semicolon();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Try)
        {
            Root_meta_external_language_java_metamodel_Try c = (Root_meta_external_language_java_metamodel_Try) code;
            addWord("try");
            doCode(c._try());
            c._catches().forEach(this::doCode);
            doOptionalCode(c._finally());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Catch)
        {
            Root_meta_external_language_java_metamodel_Catch c = (Root_meta_external_language_java_metamodel_Catch) code;
            addWord("catch");
            doParameters(Lists.immutable.with(c._parameter()));
            doCode(c._clause());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Finally)
        {
            addWord("finally");
            doCode(((Root_meta_external_language_java_metamodel_Finally) code)._clause());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Throw)
        {
            addWord("throw");
            doCode(((Root_meta_external_language_java_metamodel_Throw) code)._expression());
            semicolon();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_New)
        {
            doNew((Root_meta_external_language_java_metamodel_New) code);
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_NewArray)
        {
            Root_meta_external_language_java_metamodel_NewArray c = (Root_meta_external_language_java_metamodel_NewArray) code;
            addWord("new");
            doType(c._type());
            addText("{");
            joiningFoldable(c._arguments(), this::doCode, "", ", ", "");
            addText("}");
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_CodeMethod)
        {
            Root_meta_external_language_java_metamodel_CodeMethod c = (Root_meta_external_language_java_metamodel_CodeMethod) code;
            doModifiers(c._modifiers());
            doType(c._type());
            space();
            addText(c._name());
            doParameters(c._parameters());
            newLine();
            doCode(c._body());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_CastProxy)
        {
            doCode(((Root_meta_external_language_java_metamodel_CastProxy) code)._proxy());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Cast)
        {
            Root_meta_external_language_java_metamodel_Cast c = (Root_meta_external_language_java_metamodel_Cast) code;
            addText("(");
            doType(c._type());
            addText(")");
            space();
            maybeParentheses(c._expression(), c);
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_ThisConstructorCall)
        {
            addText("this");
            doArguments(((Root_meta_external_language_java_metamodel_ThisConstructorCall) code)._arguments());
            semicolon();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_SuperConstructorCall)
        {
            addText("super");
            doArguments(((Root_meta_external_language_java_metamodel_SuperConstructorCall) code)._arguments());
            semicolon();
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_MethodReference)
        {
            Root_meta_external_language_java_metamodel_MethodReference c = (Root_meta_external_language_java_metamodel_MethodReference) code;
            maybeInstanceParentheses(c._instance());
            addText("::");
            addText(c._methodName());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_StaticFieldAccess)
        {
            Root_meta_external_language_java_metamodel_StaticFieldAccess c = (Root_meta_external_language_java_metamodel_StaticFieldAccess) code;
            doType(c._class());
            foldable();
            addText(".");
            addText(c._fieldName());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_StaticMethodReference)
        {
            Root_meta_external_language_java_metamodel_StaticMethodReference c = (Root_meta_external_language_java_metamodel_StaticMethodReference) code;
            doType(c._class());
            addText("::");
            addText(c._methodName());
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Lambda)
        {
            Root_meta_external_language_java_metamodel_Lambda c = (Root_meta_external_language_java_metamodel_Lambda) code;
            this.scope = Scope.IN_PARAMETERS;
            joining(c._parameters(), this::doParameter, "(", ", ", ")");
            this.scope = Scope.DEFAULT;
            addText(" -> ");
            doLambdaExpression(c._expression());
        }
        else
        {
            throw new IllegalStateException("Unsupported Java code: " + code);
        }
    }

    private void doSimpleCode(Root_meta_external_language_java_metamodel_SimpleCode c)
    {
        CompiledSupport.split(CompiledSupport.replace(c._code(), "\n\n", "\n" + BLANK_LINE + "\n"), "\n").forEach(line ->
        {
            if (BLANK_LINE.equals(line) || CoreGen.trim(line).isEmpty())
            {
                blankLine();
            }
            else
            {
                addText(line);
                newLine();
            }
        });
    }

    private void doNew(Root_meta_external_language_java_metamodel_New c)
    {
        addWord("new");
        doType(c._type());
        doTypeArguments(c._typeArguments());
        doArguments(c._arguments());
        if (c instanceof Root_meta_external_language_java_metamodel_NewAnonymous)
        {
            int level = this.stack.isEmpty()
                    ? 1
                    : CompiledSupport.equal(this.stack.get(0)._package(), core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_anonymousPackage__Package_1_(this.es)) ? this.stack.size() + 1 : this.stack.size();
            this.stack.add(core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_anonymousNestedClass_Integer_1__Class_1_(level, this.es));
            openBrace();
            ((Root_meta_external_language_java_metamodel_NewAnonymous) c)._methods().forEach(this::doCode);
            closeBrace();
            this.stack.remove(this.stack.size() - 1);
        }
    }

    private void doLambdaExpression(Root_meta_external_language_java_metamodel_Code code)
    {
        if (code instanceof Root_meta_external_language_java_metamodel_Block)
        {
            RichIterable<? extends Root_meta_external_language_java_metamodel_Code> statements = ((Root_meta_external_language_java_metamodel_Block) code)._statements();
            if (statements.size() == 1 && (statements.getAny() instanceof Root_meta_external_language_java_metamodel_Return || !isStatement(statements.getAny())))
            {
                doLambdaExpression(statements.getAny());
            }
            else
            {
                doCode(code);
            }
        }
        else if (code instanceof Root_meta_external_language_java_metamodel_Return)
        {
            doCode(((Root_meta_external_language_java_metamodel_Return) code)._expression());
        }
        else
        {
            doCode(isStatement(code) ? core_external_language_java_metamodel_factories.Root_meta_external_language_java_factory_j_block_Code_MANY__Code_1_(Lists.immutable.with(code), this.es) : code);
        }
    }

    private boolean isStatement(Root_meta_external_language_java_metamodel_Code code)
    {
        return core_external_language_java_metamodel.Root_meta_external_language_java_metamodel_isStatement_Code_1__Boolean_1_(code, this.es);
    }

    private void doTypeArguments(RichIterable<? extends Root_meta_external_language_java_metamodel_Type> arguments)
    {
        if (arguments.notEmpty())
        {
            joining(arguments, this::doType, "<", ", ", ">");
        }
    }

    private void doArguments(RichIterable<? extends Root_meta_external_language_java_metamodel_Code> arguments)
    {
        joiningFoldable(arguments, this::doCode, "(", ", ", ")");
    }

    private long precedence(Root_meta_external_language_java_metamodel_Code unresolved)
    {
        Root_meta_external_language_java_metamodel_Code code = resolveDeferred(unresolved);
        if (code instanceof Root_meta_external_language_java_metamodel_PostfixExpression)
        {
            return 14;
        }
        if (code instanceof Root_meta_external_language_java_metamodel_PrefixExpression)
        {
            return 13;
        }
        if (code instanceof Root_meta_external_language_java_metamodel_CastProxy)
        {
            return precedence(((Root_meta_external_language_java_metamodel_CastProxy) code)._proxy());
        }
        if (code instanceof Root_meta_external_language_java_metamodel_Cast)
        {
            return 13;
        }
        if (code instanceof Root_meta_external_language_java_metamodel_InfixExpression)
        {
            return infixPrecedence((Root_meta_external_language_java_metamodel_InfixExpression) code);
        }
        if (code instanceof Root_meta_external_language_java_metamodel_InstanceOf)
        {
            return 9;
        }
        if (code instanceof Root_meta_external_language_java_metamodel_Conditional)
        {
            return 2;
        }
        if (code instanceof Root_meta_external_language_java_metamodel_SimpleCode)
        {
            return 0;
        }
        return ATOMIC_PRECEDENCE;
    }

    private long infixPrecedence(Root_meta_external_language_java_metamodel_InfixExpression code)
    {
        switch (code._op())
        {
            case "*":
            case "/":
            case "%":
                return 12;
            case "+":
            case "-":
                return 11;
            case "<<":
            case ">>":
            case ">>>":
                return 10;
            case "<":
            case ">":
            case "<=":
            case ">=":
                return 9;
            case "==":
            case "!=":
                return 8;
            case "&":
                return 7;
            case "^":
                return 6;
            case "|":
                return 5;
            case "&&":
                return 4;
            case "||":
                return 3;
            default:
                // Assignment operators, and the failure for unknown ones, stay defined in one place
                return core_external_language_java_metamodel_serialization.Root_meta_external_language_java_serialization_precedence_Code_1__Integer_1_(code, this.es);
        }
    }

    private Root_meta_external_language_java_metamodel_Code findProxyUnderlier(Root_meta_external_language_java_metamodel_Code code)
    {
        return code instanceof Root_meta_external_language_java_metamodel_CastProxy ? findProxyUnderlier(((Root_meta_external_language_java_metamodel_CastProxy) code)._proxy()) : code;
    }

    private void maybeParentheses(Root_meta_external_language_java_metamodel_Code code, Root_meta_external_language_java_metamodel_Code wrt)
    {
        long codePrecedence = precedence(code);
        if (codePrecedence < ATOMIC_PRECEDENCE && codePrecedence < precedence(wrt))
        {
            doCodeInParentheses(code);
        }
        else
        {
            doCode(code);
        }
    }

    private void maybeParenthesesUnlessStrictlyHigher(Root_meta_external_language_java_metamodel_Code code, Root_meta_external_language_java_metamodel_Code wrt)
    {
        if (precedence(code) <= precedence(wrt))
        {
            doCodeInParentheses(code);
        }
        else
        {
            doCode(code);
        }
    }

    private void maybeInstanceParentheses(Root_meta_external_language_java_metamodel_Code unresolved)
    {
        Root_meta_external_language_java_metamodel_Code code = resolveDeferred(unresolved);
        boolean notRequired = code instanceof Root_meta_external_language_java_metamodel_SimpleCode
                || code instanceof Root_meta_external_language_java_metamodel_This
                || code instanceof Root_meta_external_language_java_metamodel_Super
                || code instanceof Root_meta_external_language_java_metamodel_Variable
                || code instanceof Root_meta_external_language_java_metamodel_ArrayAccess
                || code instanceof Root_meta_external_language_java_metamodel_Literal
                || code instanceof Root_meta_external_language_java_metamodel_New
                || code instanceof Root_meta_external_language_java_metamodel_MethodCall
                || code instanceof Root_meta_external_language_java_metamodel_FieldAccess
                || code instanceof Root_meta_external_language_java_metamodel_StaticMethodCall
                || code instanceof Root_meta_external_language_java_metamodel_StaticFieldAccess;
        if (notRequired)
        {
            doCode(unresolved);
        }
        else
        {
            doCodeInParentheses(unresolved);
        }
    }

    private void doCodeInParentheses(Root_meta_external_language_java_metamodel_Code code)
    {
        addText("(");
        doCode(code);
        addText(")");
    }

    private void addText(String s)
    {
        if (s.isEmpty())
        {
            return;
        }
        if (this.pending.endsWith("\n"))
        {
            finishLine(this.pending);
        }
        else
        {
            this.wipLine.append(this.pending);
        }
        this.wipLine.append(s);
        this.pending = "";
    }

    private void finishLine(String terminator)
    {
        this.completeLines.append(applyFolds(this.wipLine.toString(), 0, 100)).append(terminator);
        this.pending = "";
        this.wipLine.setLength(0);
        for (int i = 0; i < this.tabDepth; i++)
        {
            this.wipLine.append(TAB);
        }
    }

    private void openBrace()
    {
        this.pending = "\n";
        addText("{");
        this.pending = "\n";
        this.tabDepth++;
    }

    private void closeBrace()
    {
        this.tabDepth--;
        this.pending = "\n";
        addText("}");
        this.pending = "\n";
    }

    private void addWord(String s)
    {
        addText(s);
        space();
    }

    private void semicolon()
    {
        this.wipLine.append(';');
        this.pending = "";
    }

    private void closeParentheses()
    {
        this.wipLine.append(')');
        this.pending = "";
    }

    private void space()
    {
        if (!this.pending.startsWith(" "))
        {
            this.pending = " ";
        }
    }

    private void newLine()
    {
        if (!this.pending.endsWith("\n"))
        {
            this.pending = "\n";
        }
    }

    private void blankLine()
    {
        if (!this.pending.endsWith("\n\n") && !isOnlyOpeningBrace())
        {
            this.pending = this.pending + (this.pending.endsWith("\n") ? "\n" : "\n\n");
        }
    }

    private boolean isOnlyOpeningBrace()
    {
        return this.wipLine.indexOf("{") >= 0 && FunctionsGen.matches(this.wipLine.toString(), " *\\{");
    }

    private void foldable()
    {
        if (this.foldLevel <= 99)
        {
            addText(foldMarker(this.foldLevel));
        }
    }

    private static String foldMarker(long level)
    {
        return level < 10 ? "|FOLD0" + level + "|" : FOLD_PREFIX + level + "|";
    }

    private <T> void joining(RichIterable<? extends T> collection, Consumer<? super T> apply, String prefix, String separator, String suffix)
    {
        addText(prefix);
        boolean first = true;
        for (T item : collection)
        {
            if (!first)
            {
                addText(separator);
            }
            apply.accept(item);
            first = false;
        }
        addSuffix(suffix);
    }

    private <T> void joiningFoldable(RichIterable<? extends T> collection, Consumer<? super T> apply, String prefix, String separator, String suffix)
    {
        this.foldLevel++;
        addText(prefix);
        foldable();
        boolean first = true;
        for (T item : collection)
        {
            if (!first)
            {
                addText(separator);
                foldable();
            }
            this.foldLevel++;
            apply.accept(item);
            this.foldLevel--;
            first = false;
        }
        this.foldLevel--;
        addSuffix(suffix);
    }

    private void addSuffix(String suffix)
    {
        if (")".equals(suffix))
        {
            closeParentheses();
        }
        else
        {
            addText(suffix);
        }
    }

    private static String applyFolds(String s, long level, long maxLength)
    {
        if (BLANK_LINE.equals(s))
        {
            return "";
        }
        if (!s.contains(FOLD_PREFIX))
        {
            return s;
        }
        String marker = foldMarker(level);
        if (!s.contains(marker))
        {
            return applyFolds(s, level + 1, maxLength);
        }
        MutableList<String> parts = Lists.mutable.empty();
        long unfoldedLength = 0;
        for (String part : CompiledSupport.split(CompiledSupport.replace(s, marker, "\n"), "\n"))
        {
            String folded = applyFolds(part, level + 1, 60);
            parts.add(folded);
            unfoldedLength += folded.length() - countNewLines(folded);
        }
        if (unfoldedLength <= maxLength)
        {
            StringBuilder unfolded = new StringBuilder();
            parts.forEach(p -> unfolded.append(p.replace("\n", "")));
            return unfolded.toString();
        }
        MutableList<String> allParts = Lists.mutable.empty();
        parts.forEach(p -> allParts.addAllIterable(CompiledSupport.split(p, "\n")));
        String prefold = allParts.get(0);
        char[] paddingChars = new char[prefold.length()];
        Arrays.fill(paddingChars, ' ');
        String padding = new String(paddingChars);
        StringBuilder result = new StringBuilder(prefold);
        for (int i = 1; i < allParts.size(); i++)
        {
            if (i > 1)
            {
                result.append('\n');
            }
            int lineStart = result.length();
            if (i > 1)
            {
                result.append(padding);
            }
            result.append(allParts.get(i));
            trimTrailingSpaces(result, lineStart);
        }
        return result.toString();
    }

    private static int countNewLines(String s)
    {
        int count = 0;
        for (int i = s.indexOf('\n'); i >= 0; i = s.indexOf('\n', i + 1))
        {
            count++;
        }
        return count;
    }

    private static void trimTrailingSpaces(StringBuilder s, int start)
    {
        int length = s.length();
        while (length > start && s.charAt(length - 1) == ' ')
        {
            length--;
        }
        s.setLength(length);
    }
}
