// Copyright 2020 Goldman Sachs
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

package org.finos.legend.engine.language.pure.grammar.test.roundtrip;

import org.finos.legend.engine.language.pure.grammar.test.TestGrammarRoundtrip;
import org.junit.Test;

public class TestMappingGrammarRoundtrip extends TestGrammarRoundtrip.TestGrammarRoundtripTestSuite
{
    @Test
    public void testSimpleModelMapping()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Product2Simple[meta_pure_mapping_modelToModel_test_shared_dest_Product2Simple]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Product2\n" +
                "    ~filter if($src.fullName == 'johndoe', |if($src.lastName == 'good', |true, |true), |false)\n" +
                "    name: $src.name,\n" +
                "    region: $src.region\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testIncludeDispatch()
    {
        testFormat("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  include mapping meta::pure::mapping::includedMapping\n" +
                "  include mapping meta::pure::mapping::DispatchMapping\n" +
                "\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Product2Simple[meta_pure_mapping_modelToModel_test_shared_dest_Product2Simple]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Product2\n" +
                "    ~filter if($src.fullName == 'johndoe', |if($src.lastName == 'good', |true, |true), |false)\n" +
                "    name: $src.name,\n" +
                "    region: $src.region\n" +
                "  }\n" +
                ")\n",
        "###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  include meta::pure::mapping::includedMapping\n" +
                "  include mapping meta::pure::mapping::DispatchMapping\n" +
                "\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Product2Simple[meta_pure_mapping_modelToModel_test_shared_dest_Product2Simple]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Product2\n" +
                "    ~filter if($src.fullName == 'johndoe', |if($src.lastName == 'good', |true, |true), |false)\n" +
                "    name: $src.name,\n" +
                "    region: $src.region\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testMappingLegacyTests()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "\n" +
                "  MappingTests\n" +
                "  [\n" +
                "    test1\n" +
                "    (\n" +
                "      query: src: meta::slang::transform::tests::Address[1]|$src.a;\n" +
                "      data:\n" +
                "      [\n" +
                "      ];\n" +
                "      assert: 'assertString';\n" +
                "    ),\n" +
                "    test2\n" +
                "    (\n" +
                "      query: |model::domain::Target.all()->graphFetchChecked(#{model::domain::Target{name}}#)->serialize(#{model::domain::Target{name}}#);\n" +
                "      data:\n" +
                "      [\n" +
                "        <Object, JSON, model::domain::Source, '{\"oneName\":\"oneName 2\",\"anotherName\":\"anotherName 16\",\"oneDate\":\"2020-02-05\",\"anotherDate\":\"2020-04-13\",\"oneNumber\":24,\"anotherNumber\":29}'>,\n" +
                "        <Object, XML, SourceClass, '{\"defects\":[],\"value\":{\"name\":\"oneName 99\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 99\"},\"source\":{\"number\":1,\"record\":\"{\\\"oneName\\\":\\\"oneName 99\\\",\\\"anotherName\\\":\\\"{\\\\\"anotherOne\\\\\":\\\\\"movie\\\\\"}\\\"}\"}}}'>\n" +
                "      ];\n" +
                // This is a very deeply nested string that represents a JSON, we must be extremely careful with (un)escaping this during serialization or parsing
                "      assert: '{\"defects\":[],\"value\":{\"name\":\"oneName 99\"},\"source\":{\"defects\":[],\"value\":{\"oneName\":\"oneName 99\"},\"source\":{\"number\":1,\"record\":\"{\\\"oneName\\\":\\\"oneName 99\\\",\\\"anotherName\\\":\\\"{\\\\\"anotherOne\\\\\":\\\\\"movie\\\\\"}\\\"}\"}}}';\n" +
                "    )\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testSimpleTestSuite()
    {
        test("###Mapping\n" +
                "Mapping testing::mapping\n" +
                "(\n" +
                "  *testing::Person[testing_Person]: Pure\n" +
                "  {\n" +
                "    ~src testing::other::NPerson\n" +
                "    fullName: $src.firstName + ' ' + $src.lastName\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      doc: 'myDoc';\n" +
                "      function: |testing::Person.all()->graphFetch(#{testing::Person{fullName}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          doc: 'my test';\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                test::example::model:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    testMapping::TestData\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{\"fullName\":[\"john doe\"]';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    },\n" +
                "    testSuite2:\n" +
                "    {\n" +
                "      doc: 'myDoc';\n" +
                "      function: |testing::Person.all()->graphFetch(#{testing::Person{fullName}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          doc: 'my test';\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                test::example::model:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    testMapping::TestData\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{\"fullName\":[\"john doe\"]';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");

    }

    @Test
    public void testTestSuiteWithRelationTestDataAndAssertion()
    {
        test("###Mapping\n" +
                "Mapping testing::mapping\n" +
                "(\n" +
                "  *testing::Person[testing_Person]: Pure\n" +
                "  {\n" +
                "    ~src testing::other::NPerson\n" +
                "    fullName: $src.firstName + ' ' + $src.lastName\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      function: |testing::Person.all()->graphFetch(#{testing::Person{fullName}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            store::TestDB:\n" +
                "              Relation\n" +
                "              #{\n" +
                "                default.PersonTable:\n" +
                "                    id, firstName\n" +
                "                    1 , John;\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              Relation\n" +
                "              #{\n" +
                "                  fullName\n" +
                "                  john;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testMappingWithTestSuites()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      function: src: meta::pure::mapping::modelToModel::test::shared::src::_S_Person[1]|$src.a;\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            test::db:\n" +
                "              Reference\n" +
                "              #{\n" +
                "                testMapping::TestData\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testMappingTestableAndLegacyTests()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "\n" +
                "  MappingTests\n" +
                "  [\n" +
                "    test1\n" +
                "    (\n" +
                "      query: src: meta::slang::transform::tests::Address[1]|$src.a;\n" +
                "      data:\n" +
                "      [\n" +
                "      ];\n" +
                "      assert: 'assertString';\n" +
                "    )\n" +
                "  ]\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      doc: 'myDoc';\n" +
                "      function: |testing::Person.all()->graphFetch(#{testing::Person{fullName}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          doc: 'my test';\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                test::example::model:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    testMapping::TestData\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{\"fullName\":[\"john doe\"]';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testMappingWithTestSuitesWithMultipleTestData()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      doc: 'myDoc';\n" +
                "      function: src: meta::pure::mapping::modelToModel::test::shared::src::_S_Person[1]|$src.a;\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                meta::pure::mapping::modelToModel::test::shared::src::_S_Firm:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    testMapping::Firm::TestData\n" +
                "                  }#,\n" +
                "                meta::pure::mapping::modelToModel::test::shared::src::_S_Person:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        },\n" +
                "        test2:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                meta::pure::mapping::modelToModel::test::shared::src::_S_Firm:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    testMapping::Firm::TestData\n" +
                "                  }#,\n" +
                "                meta::pure::mapping::modelToModel::test::shared::src::_S_Person:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testMappingWithTestSuitesWithMultipleTestAssertions()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    testSuite1:\n" +
                "    {\n" +
                "      function: src: meta::pure::mapping::modelToModel::test::shared::src::_S_Person[1]|$src.a;\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            ModelStore:\n" +
                "              ModelStore\n" +
                "              #{\n" +
                "                meta::pure::mapping::modelToModel::test::shared::src::_S_Person:\n" +
                "                  Reference\n" +
                "                  #{\n" +
                "                    testMapping::Person::TestData\n" +
                "                  }#\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            assert1:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#;\n" +
                "              }#,\n" +
                "            assert2:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '{ \"kerberos\": \"dummy kerberos\", \"employeeID\": \"dummy id\", \"title\": \"dummy title\", \"firstName\": \"dummy firstName\", \"lastName\": \"dummy lastname\", \"countryCode\": \"dummy countryCode\" }';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testEnumerationMapping()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::mapping::enumerationMapping\n" +
                "(\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::TargetProductType: EnumerationMapping TargetProductTypeMapping\n" +
                "  {\n" +
                "    TP1: ['MP1'],\n" +
                "    TP2: ['MP2', 'MP3']\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::TargetProductType: EnumerationMapping TargetProductTypeMapping2\n" +
                "  {\n" +
                "    TP3: ['MP21'],\n" +
                "    TP4: ['MP22', 'MP23']\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::TargetTradeType: EnumerationMapping TargetTradeTypeMapping\n" +
                "  {\n" +
                "    TT1: [Enum.MT1],\n" +
                "    TT2: [Enum.MT2, Enum.MT3]\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::TargetTradeType: EnumerationMapping TargetTradeTypeMapping2\n" +
                "  {\n" +
                "    TT3: [My::Enum.MT21],\n" +
                "    TT4: [My::Enum.MT22, My::Enum.MT23]\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::MiddleProductType: EnumerationMapping MiddleProductTypeMapping\n" +
                "  {\n" +
                "    MP1: [10],\n" +
                "    MP2: [20],\n" +
                "    MP3: [30, 40]\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::MiddleTradeType: EnumerationMapping MiddleTradeTypeMapping\n" +
                "  {\n" +
                "    MT1: [100],\n" +
                "    MT2: [200],\n" +
                "    MT3: [300, 400]\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::MiddleProductType2: EnumerationMapping MiddleProductType2Mapping\n" +
                "  {\n" +
                "    MP21: [10],\n" +
                "    MP22: [20],\n" +
                "    MP23: [30, 40]\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::MiddleTradeType2: EnumerationMapping MiddleTradeType2Mapping\n" +
                "  {\n" +
                "    MT21: [100],\n" +
                "    MT22: [200],\n" +
                "    MT23: [300, 400]\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::enumerationMapping::enumToEnum::model::DayCount: EnumerationMapping\n" +
                "  {\n" +
                "    '30_ACT': [My::DayCount.'30_ACT'],\n" +
                "    '30_360': [My::DayCount.'30_360']\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testEnumerationMappingId()
    {
        test("###Mapping\n" +
                "Mapping ui::meta::something::tests::mapping::enumeration::model::mapping::employeeTestMapping\n" +
                "(\n" +
                "  *ui::meta::something::tests::mapping::enumeration::model::domain::Employee[ui_meta_something_tests_mapping_enumeration_model_domain_Employee]: Pure\n" +
                "  {\n" +
                "    ~src ui::meta::something::tests::mapping::enumeration::model::domain::EmployeeSource\n" +
                "    type: EnumerationMapping Foo: $src.id->toString(),\n" +
                "    dateOfHire: $src.active\n" +
                "  }\n" +
                "\n" +
                "  ui::meta::something::tests::mapping::enumeration::model::domain::EmployeeType: EnumerationMapping\n" +
                "  {\n" +
                "    CONTRACT: ['FTC', 'FTO'],\n" +
                "    FULL_TIME: ['A']\n" +
                "  }\n" +
                "  ui::meta::something::tests::mapping::enumeration::model::domain::YesNo: EnumerationMapping YesNoEnumerationMapping\n" +
                "  {\n" +
                "    YES: [1],\n" +
                "    NO: [0]\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testEnumerationMappingWithSpecialCharacters()
    {
        test("###Mapping\n" +
                "Mapping ui::meta::something::tests::mapping::enumeration::model::mapping::employeeTestMapping\n" +
                "(\n" +
                "  demo::EnumWithSpace: EnumerationMapping\n" +
                "  {\n" +
                "    'ENUM VALUE WITH SPACE': ['Dummy Value']\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testUnionModelMapping()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::union::unionModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(p1,p2)\n" +
                "  }\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Firm[meta_pure_mapping_modelToModel_test_shared_dest_Firm]: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(f1,f2)\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::shared::dest::Firm[f1]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Firm\n" +
                "    legalName: 'f1 / ' + $src.name\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::shared::dest::Firm[f2]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Firm\n" +
                "    legalName: 'f2 / ' + $src.name\n" +
                "  }\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Address[meta_pure_mapping_modelToModel_test_shared_dest_Address]: Pure\n" +
                "  {\n" +
                "    street: 'streetConstant'\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::shared::dest::Person[p1]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Person\n" +
                "    ~filter $src.fullName->startsWith('Johny')\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    addresses[meta_pure_mapping_modelToModel_test_shared_dest_Address]: $src.addresses,\n" +
                "    firm[f1]: $src.firm\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::shared::dest::Person[p2]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_Person\n" +
                "    ~filter $src.fullName->startsWith('_')\n" +
                "    firstName: 'N/A',\n" +
                "    lastName: 'N/A',\n" +
                "    firm[f2]: $src.firm\n" +
                "  }\n" +
                ")\n");
    }


    @Test
    public void testMergeModelMapping()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::alloy::merge::SimpleMergeModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::alloy::merge::Person: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::merge_OperationSetImplementation_1__SetImplementation_MANY_([p1,p2,p3],{s1: meta::pure::mapping::modelToModel::test::alloy::merge::SourcePersonWithFirstName[1], s2: meta::pure::mapping::modelToModel::test::alloy::merge::SourcePersonWithLastName[1], s3: meta::pure::mapping::modelToModel::test::alloy::merge::SourcePersonWithAge[1]|($s1.id == $s2.id) && ($s1.id == $s3.id)})\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::alloy::merge::Person[p1]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::alloy::merge::SourcePersonWithFirstName\n" +
                "    firstName: $src.sourceFirstName,\n" +
                "    address: $src.sourceAddress\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::alloy::merge::Person[p2]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::alloy::merge::SourcePersonWithLastName\n" +
                "    lastName: $src.sourceLastName\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::alloy::merge::Person[p3]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::alloy::merge::SourcePersonWithAge\n" +
                "    age: $src.sourceAge\n" +
                "  }\n" +
                "  meta::pure::mapping::modelToModel::test::alloy::merge::Address: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::alloy::merge::SourceAddress\n" +
                "    street: $src.sourceStreet\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testMappingWithImport()
    {
        testWithSectionInfoPreserved("Class anything::goes\n" +
                "{\n" +
                "  name: String[*];\n" +
                "}\n" +
                "\n" +
                "Enum anything::else::goes\n" +
                "{\n" +
                "  b\n" +
                "}\n" +
                "\n\n" +
                "###Mapping\n" +
                "import anything::*;\n" +
                "import anything::else::*;\n" +
                "Mapping anything::A\n" +
                "(\n" +
                ")\n");
    }

    @Test
    public void testMappingWithUnitTypeProperties()
    {
        test("###Mapping\n" +
                "Mapping test::decomposeMapping\n" +
                "(\n" +
                "  *test::_Person: Pure\n" +
                "  {\n" +
                "    ~src test::Person\n" +
                "    weightUnit: $src.weight->unitType(),\n" +
                "    weightValue: $src.weight->unitValue()\n" +
                "  }\n" +
                ")\n\n" +
                "Mapping test::composeMapping\n" +
                "(\n" +
                "  *test::Person: Pure\n" +
                "  {\n" +
                "    ~src test::_Person\n" +
                "    weight: test::Mass~Kilogram->newUnit($src.weightValue)->cast(@test::Mass~Kilogram)\n" +
                "  }\n" +
                ")\n\n" +
                "Mapping test::convertMapping\n" +
                "(\n" +
                "  *test::PersonWithPound: Pure\n" +
                "  {\n" +
                "    ~src test::Person\n" +
                "    weight: $src.weight->convert(test::Mass~Pound)->cast(@test::Mass~Pound)\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testModelMappingWithLocalProperties()
    {
        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    +prop1: String[1]: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping meta::pure::mapping::modelToModel::test::simple::simpleModelMapping\n" +
                "(\n" +
                "  *meta::pure::mapping::modelToModel::test::shared::dest::Person[meta_pure_mapping_modelToModel_test_shared_dest_Person]: Pure\n" +
                "  {\n" +
                "    ~src meta::pure::mapping::modelToModel::test::shared::src::_S_Person\n" +
                "    +prop1: String[1]: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    +prop2: Integer[1]: 1,\n" +
                "    +prop3: Float[1]: 1.0,\n" +
                "    +prop4: Boolean[1]: true,\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    testing: if($src.fullName == 'johndoe', |if($src.lastName == 'good', |'true', |'maybe'), |'false')\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testCrossStoreAssociationMapping()
    {
        test("###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties\n" +
                "(\n" +
                "  test::Person[p]: Pure\n" +
                "  {\n" +
                "    ~src test::Person\n" +
                "    +firmId: Integer[1]: 1,\n" +
                "    name: $src.name\n" +
                "  }\n" +
                "  test::Firm[f]: Pure\n" +
                "  {\n" +
                "    ~src test::Firm\n" +
                "    id: $src.id,\n" +
                "    legalName: $src.legalName\n" +
                "  }\n" +
                "\n" +
                "  test::Firm_Person: XStore\n" +
                "  {\n" +
                "    employer[p, f]: $this.firmId == $that.id,\n" +
                "    employer: $this.firmId == $that.id\n" +
                "  }\n" +
                "  test::Firm_Person[p1]: XStore\n" +
                "  {\n" +
                "    employer[p, f]: $this.firmId == $that.id,\n" +
                "    employer: $this.firmId == $that.id\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testCrossStoreAssociationMappingWithMilestoning()
    {
        test("Class <<temporal.businesstemporal>> test::Firm_Milestoned\n" +
                "{\n" +
                "  id: Integer[1];\n" +
                "  legalName: String[1];\n" +
                "}\n" +
                "\n" +
                "Class <<temporal.businesstemporal>> test::Person_Milestoned\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "\n" +
                "Association test::Firm_Person_Milestoned\n" +
                "{\n" +
                "  employer: test::Firm_Milestoned[1];\n" +
                "  employees: test::Person_Milestoned[*];\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::crossPropertyMappingWithLocalProperties_Milestoned\n" +
                "(\n" +
                "  test::Person_Milestoned[p]: Pure\n" +
                "  {\n" +
                "    ~src test::Person_Milestoned\n" +
                "    +firmId: Integer[1]: 1,\n" +
                "    name: $src.name\n" +
                "  }\n" +
                "  test::Firm_Milestoned[f]: Pure\n" +
                "  {\n" +
                "    ~src test::Firm_Milestoned\n" +
                "    id: $src.id,\n" +
                "    legalName: $src.legalName\n" +
                "  }\n" +
                "\n" +
                "  test::Firm_Person_Milestoned: XStore\n" +
                "  {\n" +
                "    employer[p, f]: $this.firmId == $that.id\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testAggregationAware()
    {
        test("Class test::Product\n" +
                "{\n" +
                "  id: Integer[1];\n" +
                "  producer: test::Person[1];\n" +
                "  price: Float[1];\n" +
                "}\n" +
                "\n" +
                "Class test::DiscountedProduct extends test::Product\n" +
                "{\n" +
                "  discount: Float[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Person\n" +
                "{\n" +
                "  name: String[1];\n" +
                "}\n" +
                "\n" +
                "Class test::Service\n" +
                "{\n" +
                "  id: Integer[1];\n" +
                "  provider: test::Person[1];\n" +
                "  price: Float[1];\n" +
                "}\n" +
                "\n" +
                "function meta::pure::functions::math::sum(numbers: Float[*]): Float[1]\n" +
                "{\n" +
                "  $numbers->plus()\n" +
                "}\n" +
                "\n" +
                "\n" +
                "###Mapping\n" +
                "Mapping test::map\n" +
                "(\n" +
                "  test::Person: Pure\n" +
                "  {\n" +
                "    ~src test::Person\n" +
                "    name: $src.name\n" +
                "  }\n" +
                "  test::DiscountedProduct[PR]: AggregationAware \n" +
                "  {\n" +
                "    Views: [\n" +
                "      (\n" +
                "        ~modelOperation: {\n" +
                "          ~canAggregate true,\n" +
                "          ~groupByFunctions (\n" +
                "            $this.id\n" +
                "          ),\n" +
                "          ~aggregateValues (\n" +
                "            ( ~mapFn:$this.price , ~aggregateFn: $mapped->sum() )\n" +
                "          )\n" +
                "        },\n" +
                "        ~aggregateMapping: Pure\n" +
                "        {\n" +
                "          ~src test::Service\n" +
                "          price: $src.price,\n" +
                "          producer: $src.provider\n" +
                "        }\n" +
                "      )\n" +
                "    ],\n" +
                "    ~mainMapping: Pure\n" +
                "    {\n" +
                "      ~src test::DiscountedProduct\n" +
                "      price: $src.price,\n" +
                "      producer: $src.producer,\n" +
                "      discount: $src.discount\n" +
                "    }\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testComplexPropertyMappedToComplexSourceWithoutClassMapping()
    {
        test("###Mapping\n" +
                "Mapping test::Mapping\n" +
                "(\n" +
                "  *test::dest::Person: Pure\n" +
                "  {\n" +
                "    ~src test::src::_S_Person\n" +
                "    firstName: $src.fullName->substring(0, $src.fullName->indexOf(' ')),\n" +
                "    lastName: $src.fullName->substring($src.fullName->indexOf(' ') + 1, $src.fullName->length()),\n" +
                "    firm: $src.firm\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMapping()
    {
        // Empty property mappings are allowed
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[my_Person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName,\n" +
                "    firm: jsonColumn\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[p]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: 'first name',\n" +
                "    firm: 'firm \"name\"',\n" +
                "    +localProp: String[0..1]: localProp\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName,\n" +
                "    firm: Binding my::FirmBinding : firmDetails,\n" +
                "    +localProp: String[1]: localProp\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName,\n" +
                "    status: EnumerationMapping statusMapping : STATUS\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName,\n" +
                "    status: EnumerationMapping statusMapping : STATUS\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingModelJoin()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    firm: modelJoin({p, f|$p.firmId == $f.id})\n" +
                "  }\n" +
                "  *my::Firm[firm]: Relation\n" +
                "  {\n" +
                "    ~func my::firmFunc():Any[1]\n" +
                "    legalName: LEGALNAME\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingQualifiedModelJoin()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    firm: meta::pure::functions::relation::modelJoin({p, f|$p.firmId == $f.id})\n" +
                "  }\n" +
                "  *my::Firm[firm]: Relation\n" +
                "  {\n" +
                "    ~func my::firmFunc():Any[1]\n" +
                "    legalName: LEGALNAME\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingModelJoinWithInferredTarget()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    firm: modelJoin({p, f|$p.firmId == $f.id})\n" +
                "  }\n" +
                "  *my::Firm[firm]: Relation\n" +
                "  {\n" +
                "    ~func my::firmFunc():Any[1]\n" +
                "    legalName: LEGALNAME\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingLocalPropertyModelJoin()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firstName: FIRSTNAME,\n" +
                "    +employer: my::Firm[0..1]: modelJoin({p, f|$p.firmId == $f.id})\n" +
                "  }\n" +
                "  *my::Firm[firm]: Relation\n" +
                "  {\n" +
                "    ~func my::firmFunc():Any[1]\n" +
                "    legalName: LEGALNAME\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingNavigationJoin()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firmName: $src->navigationJoin(my::firmRel(), {p, f|$p.FIRMID == $f.ID}).LEGALNAME\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingFilterJoin()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firstName: $src->filterJoin(my::firmRel(), {p, f|$p.FIRMID == $f.ID}).FIRSTNAME\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationMappingChainedNavigationJoin()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc():Any[1]\n" +
                "    firmCity: $src->navigationJoin(my::firmRel(), {p, f|$p.FIRMID == $f.ID})->navigationJoin(my::addressRel(), {f, a|$f.ADDRESSID == $a.ID}).CITY\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionEmbeddedMapping()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName,\n" +
                "    address\n" +
                "    (\n" +
                "      street: STREET,\n" +
                "      city: CITY\n" +
                "    )\n" +
                "  }\n" +
                ")\n");

        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName,\n" +
                "    address () Inline [addressSet]\n" +
                "  }\n" +
                "  *my::Address[addressSet]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    street: STREET,\n" +
                "    city: CITY\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingStringConstant()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    kind: ('F'),\n" +
                "    firstName: firstName\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithPrimaryKey()
    {
        // Single PK — no brackets.
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    ~primaryKey: firstName\n" +
                "    firstName: firstName,\n" +
                "    firm: jsonColumn\n" +
                "  }\n" +
                ")\n");

        // Multi PK — bracketed.
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Relation<Any>[1]\n" +
                "    ~primaryKey: [firstName, lastName]\n" +
                "    firstName: firstName,\n" +
                "    lastName: lastName,\n" +
                "    firm: jsonColumn\n" +
                "  }\n" +
                ")\n");

        // Legacy `[col]` for single PK is accepted and normalised to bracket-less.
        testFormat("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    ~primaryKey: firstName\n" +
                "    firstName: firstName,\n" +
                "    firm: jsonColumn\n" +
                "  }\n" +
                ")\n",
                "###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    ~primaryKey: [firstName]\n" +
                "    firstName: firstName,\n" +
                "    firm: jsonColumn\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithTestSuite()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName\n" +
                "  }\n" +
                "\n" +
                "  testSuites:\n" +
                "  [\n" +
                "    personSuite:\n" +
                "    {\n" +
                "      function: |my::Person.all()->graphFetch(#{my::Person{firstName}}#);\n" +
                "      tests:\n" +
                "      [\n" +
                "        test1:\n" +
                "        {\n" +
                "          data:\n" +
                "          [\n" +
                "            store::TestDB:\n" +
                "              Reference\n" +
                "              #{\n" +
                "                my::data::PersonData\n" +
                "              }#\n" +
                "          ];\n" +
                "          asserts:\n" +
                "          [\n" +
                "            shouldMatch:\n" +
                "              EqualToJson\n" +
                "              #{\n" +
                "                expected:\n" +
                "                  ExternalFormat\n" +
                "                  #{\n" +
                "                    contentType: 'application/json';\n" +
                "                    data: '[{\"firstName\":\"John\"}]';\n" +
                "                  }#;\n" +
                "              }#\n" +
                "          ];\n" +
                "        }\n" +
                "      ];\n" +
                "    }\n" +
                "  ]\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionUnionMapping()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::unionMapping\n" +
                "(\n" +
                "  *my::Person: Operation\n" +
                "  {\n" +
                "    meta::pure::router::operations::union_OperationSetImplementation_1__SetImplementation_MANY_(p1,p2)\n" +
                "  }\n" +
                "  my::Person[p1]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc1():Any[1]\n" +
                "    firstName: firstName\n" +
                "  }\n" +
                "  my::Person[p2]: Relation\n" +
                "  {\n" +
                "    ~func my::personFunc2():Any[1]\n" +
                "    firstName: firstName\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithInclude()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  include mapping mappingPackage::baseMapping\n" +
                "\n" +
                "  *my::Person[person]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testRelationFunctionMappingWithExtends()
    {
        test("###Mapping\n" +
                "Mapping mappingPackage::myMapping\n" +
                "(\n" +
                "  *my::Person[parent]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    firstName: firstName\n" +
                "  }\n" +
                "  *my::Person[child] extends [parent]: Relation\n" +
                "  {\n" +
                "    ~func my::testFunc():Any[1]\n" +
                "    lastName: lastName\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMapping()
    {
        test("###Mapping\n" +
                "Mapping test::myMapping\n" +
                "(\n" +
                "  test::Firm_Person: ModelJoin\n" +
                "  {\n" +
                "    {firm: test::Firm[1], person: test::Person[1]|$firm.id == $person.firmId}\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMappingWithId()
    {
        test("###Mapping\n" +
                "Mapping test::myMapping\n" +
                "(\n" +
                "  test::Firm_Person[myId]: ModelJoin\n" +
                "  {\n" +
                "    {firm: test::Firm[1], person: test::Person[1]|$firm.id == $person.firmId}\n" +
                "  }\n" +
                ")\n");
    }

    @Test
    public void testModelJoinAssociationMappingComplexExpression()
    {
        test("###Mapping\n" +
                "Mapping test::myMapping\n" +
                "(\n" +
                "  test::Firm_Person: ModelJoin\n" +
                "  {\n" +
                "    {firm: test::Firm[1], person: test::Person[1]|($firm.id == $person.firmId) && ($firm.name == $person.firmName)}\n" +
                "  }\n" +
                ")\n");
    }
}
