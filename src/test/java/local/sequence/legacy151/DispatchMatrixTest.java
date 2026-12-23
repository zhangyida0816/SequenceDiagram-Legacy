package local.sequence.legacy151;

import com.intellij.testFramework.fixtures.LightJavaCodeInsightFixtureTestCase;
import local.sequence.legacy151.diagram.Display;
import local.sequence.legacy151.diagram.Model;
import local.sequence.legacy151.generator.SequenceGenerator;
import local.sequence.legacy151.generator.SequenceParams;
import local.sequence.legacy151.generator.filters.ProjectOnlyFilter;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Compare the emitted leaf names and order to a real JDK 8 run (Test-Java8.ps1). */
public class DispatchMatrixTest extends LightJavaCodeInsightFixtureTestCase {
    private static final Path INPUT = Path.of("validation", "dispatch");

    @Override protected com.intellij.testFramework.LightProjectDescriptor getProjectDescriptor() { return JAVA_8; }

    private void check(String name) throws Exception {
        var root = myFixture.addClass(Files.readString(INPUT.resolve(name).resolve("Root.java")));
        var entry = root.findMethodsByName("entry", false)[0];
        String expected = Files.readAllLines(INPUT.resolve("runtime8.txt")).stream()
                .filter(x -> x.startsWith(name + " ")).findFirst().orElseThrow().substring(name.length()).trim();
        for (String mode : List.of("default", "smart", "all", "direct")) {
            var params = SequenceParams.fromSettings();
            if (mode.equals("all")) {
                params = new SequenceParams();
                params.exclude(new ProjectOnlyFilter(true));
            }
            if (!mode.equals("default")) {
                params.setMaxDepth(10);
                params.setSmartInterface(!mode.equals("direct"));
            } else {
                assertEquals(5, params.getMaxDepth());
                assertFalse(params.isSmartInterface());
            }
            var generator = new SequenceGenerator(params);
            var tree = generator.generate(entry);
            String uml = tree.generatePuml();
            Path dir = Files.createDirectories(Path.of("build", "dispatch-matrix", name, mode));
            Files.writeString(dir.resolve("actual.puml"), uml);
            var sdt = dir.resolve("actual.sdt");
            Files.writeString(sdt, tree.generateSequence());
            String summary = generator.stats().summary(params.getMaxDepth());
            Files.writeString(dir.resolve("summary.txt"), summary + "\n" + generator.stats().details());
            assertFalse(Display.prepare(tree.generateSequence()).diagram().isEmpty());
            var loaded = Model.prepareLoad(sdt.toFile());
            assertEquals(tree.generateSequence(), loaded.text().stripTrailing());
            assertEquals(uml, loaded.tree().generatePuml());
            String actual = String.join(" ", uml.lines().filter(x -> x.contains(" -> ") && x.endsWith("Leaf"))
                    .map(x -> x.substring(x.indexOf(" : ") + 3)).toList());
            Files.writeString(dir.resolve("leaf.txt"), actual);
            // Two wrappers require seven calls. The five-level view must stop at the third run.
            if (mode.equals("default") && name.equals("RepeatedType")) {
                assertTrue(summary, summary.contains("At limit 1") && summary.contains("Cycles 0"));
                assertEquals(3L, uml.lines().filter(x -> x.endsWith(" : run")).count());
                assertEquals("", actual);
            } else {
                assertEquals(mode + "\n" + uml, expected, actual);
            }
        }
    }

    public void testAliasSwap() throws Exception { check("AliasSwap"); }
    public void testAnonymousFactory() throws Exception { check("AnonymousFactory"); }
    public void testAnonymousHook() throws Exception { check("AnonymousHook"); }
    public void testAnonymousInit() throws Exception { check("AnonymousInit"); }
    public void testAnonymousPort() throws Exception { check("AnonymousPort"); }
    public void testArrayRead() throws Exception { check("ArrayRead"); }
    public void testCallbackViaArray() throws Exception { check("CallbackViaArray"); }
    public void testCallbackViaField() throws Exception { check("CallbackViaField"); }
    public void testCallbackViaHelper() throws Exception { check("CallbackViaHelper"); }
    public void testCallbackViaParam() throws Exception { check("CallbackViaParam"); }
    public void testCapturedField() throws Exception { check("CapturedField"); }
    public void testConstructorParam() throws Exception { check("ConstructorParam"); }
    public void testConstructorReference() throws Exception { check("ConstructorReference"); }
    public void testDefaultCallingSam() throws Exception { check("DefaultCallingSam"); }
    public void testDifferentInstance() throws Exception { check("DifferentInstance"); }
    public void testDirectFactory() throws Exception { check("DirectFactory"); }
    public void testDirectSwap() throws Exception { check("DirectSwap"); }
    public void testExplicitConstructorReference() throws Exception { check("ExplicitConstructorReference"); }
    public void testExplicitHook() throws Exception { check("ExplicitHook"); }
    public void testExplicitParentInit() throws Exception { check("ExplicitParentInit"); }
    public void testFactoryLocal() throws Exception { check("FactoryLocal"); }
    public void testFactoryReference() throws Exception { check("FactoryReference"); }
    public void testFieldReference() throws Exception { check("FieldReference"); }
    public void testGenericIdentity() throws Exception { check("GenericIdentity"); }
    public void testGetterControl() throws Exception { check("GetterControl"); }
    public void testGetterOverride() throws Exception { check("GetterOverride"); }
    public void testImplicitHook() throws Exception { check("ImplicitHook"); }
    public void testImplicitParentInit() throws Exception { check("ImplicitParentInit"); }
    public void testInheritedInterface() throws Exception { check("InheritedInterface"); }
    public void testInheritedRef() throws Exception { check("InheritedRef"); }
    public void testInnerBlock() throws Exception { check("InnerBlock"); }
    public void testInterfaceDefault() throws Exception { check("InterfaceDefault"); }
    public void testInterfaceFactory() throws Exception { check("InterfaceFactory"); }
    public void testInterfaceReference() throws Exception { check("InterfaceReference"); }
    public void testJobSwap() throws Exception { check("JobSwap"); }
    public void testLambdaArgument() throws Exception { check("LambdaArgument"); }
    public void testLocalReassign() throws Exception { check("LocalReassign"); }
    public void testNestedFactory() throws Exception { check("NestedFactory"); }
    public void testNestedRead() throws Exception { check("NestedRead"); }
    public void testOverload() throws Exception { check("Overload"); }
    public void testParameterReassign() throws Exception { check("ParameterReassign"); }
    public void testReadSwapRead() throws Exception { check("ReadSwapRead"); }
    public void testReentrantCallback() throws Exception { check("ReentrantCallback"); }
    public void testReentrantPlain() throws Exception { check("ReentrantPlain"); }
    public void testReferenceAlias() throws Exception { check("ReferenceAlias"); }
    public void testRepeatedType() throws Exception { check("RepeatedType"); }
    public void testReturnParameter() throws Exception { check("ReturnParameter"); }
    public void testSameNameLocal() throws Exception { check("SameNameLocal"); }
    public void testSameNameTypes() throws Exception { check("SameNameTypes"); }
    public void testSelfMutatingOwner() throws Exception { check("SelfMutatingOwner"); }
    public void testSelfMutatingPort() throws Exception { check("SelfMutatingPort"); }
    public void testThisDelegation() throws Exception { check("ThisDelegation"); }
    public void testUnboundInterface() throws Exception { check("UnboundInterface"); }
    public void testVarargs() throws Exception { check("Varargs"); }

    public void testExtraAnonymousCapture() throws Exception { check("ExtraAnonymousCapture"); }
    public void testExtraAnonymousImplicitOuter() throws Exception { check("ExtraAnonymousImplicitOuter"); }
    public void testExtraAnonymousOuter() throws Exception { check("ExtraAnonymousOuter"); }
    public void testExtraArrayEval() throws Exception { check("ExtraArrayEval"); }
    public void testExtraArrayNested() throws Exception { check("ExtraArrayNested"); }
    public void testExtraArrayReceiver() throws Exception { check("ExtraArrayReceiver"); }
    public void testExtraArrayVarargs() throws Exception { check("ExtraArrayVarargs"); }
    public void testExtraFactoryCallback() throws Exception { check("ExtraFactoryCallback"); }
    public void testExtraFactoryIndependence() throws Exception { check("ExtraFactoryIndependence"); }
    public void testExtraFactoryLayers() throws Exception { check("ExtraFactoryLayers"); }
    public void testExtraFieldEval() throws Exception { check("ExtraFieldEval"); }
    public void testExtraFieldGetterSetter() throws Exception { check("ExtraFieldGetterSetter"); }
    public void testExtraLambdaArguments() throws Exception { check("ExtraLambdaArguments"); }
    public void testExtraLambdaArray() throws Exception { check("ExtraLambdaArray"); }
    public void testExtraLambdaCapture() throws Exception { check("ExtraLambdaCapture"); }
    public void testExtraLambdaCast() throws Exception { check("ExtraLambdaCast"); }
    public void testExtraLambdaConstructor() throws Exception { check("ExtraLambdaConstructor"); }
    public void testExtraLambdaFactory() throws Exception { check("ExtraLambdaFactory"); }
    public void testExtraLambdaField() throws Exception { check("ExtraLambdaField"); }
    public void testExtraLambdaFieldInitializer() throws Exception { check("ExtraLambdaFieldInitializer"); }
    public void testExtraOuterMember() throws Exception { check("ExtraOuterMember"); }
    public void testExtraReturnedThis() throws Exception { check("ExtraReturnedThis"); }
    public void testExtraStaticValue() throws Exception { check("ExtraStaticValue"); }
    public void testExtraVarargRef() throws Exception { check("ExtraVarargRef"); }
}
