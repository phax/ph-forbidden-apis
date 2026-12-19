/*
 * Copyright (C) 2016-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.forbiddenapis.benchmark;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.io.PushbackReader;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.CompilerControl;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import com.helger.base.io.nonblocking.NonBlockingBufferedInputStream;
import com.helger.base.io.nonblocking.NonBlockingBufferedOutputStream;
import com.helger.base.io.nonblocking.NonBlockingBufferedReader;
import com.helger.base.io.nonblocking.NonBlockingBufferedWriter;
import com.helger.base.io.nonblocking.NonBlockingByteArrayInputStream;
import com.helger.base.io.nonblocking.NonBlockingByteArrayOutputStream;
import com.helger.base.io.nonblocking.NonBlockingPushbackInputStream;
import com.helger.base.io.nonblocking.NonBlockingPushbackReader;
import com.helger.base.io.nonblocking.NonBlockingStringReader;
import com.helger.base.io.nonblocking.NonBlockingStringWriter;
import com.helger.base.rt.NonBlockingProperties;
import com.helger.base.string.StringHelper;
import com.helger.base.string.StringReplace;

/**
 * Compares the JDK classes banned by ph-forbidden-apis with their ph-commons replacements. All
 * streams are handed to a method that is never inlined, like real code that passes a stream to a
 * library, so that the JIT cannot remove the locks by escape analysis. The "Local" variants keep
 * the stream local to show what lock elision does.
 */
@State (Scope.Thread)
@BenchmarkMode (Mode.AverageTime)
@OutputTimeUnit (TimeUnit.MICROSECONDS)
@Warmup (iterations = 4, time = 1)
@Measurement (iterations = 5, time = 1)
@Fork (value = 2)
public class ForbiddenApisBenchmark
{
  private static final int SIZE = 16 * 1024;
  private static final int KEYS = 100;

  private byte [] m_aBytes;
  private String m_sText;
  private String m_sLines;
  private String m_sCsv;
  private String m_sCsv2;
  private String [] m_aKeys;
  private Properties m_aJdkProps;
  private NonBlockingProperties m_aPhProps;

  @Setup
  public void setup ()
  {
    final StringBuilder aSB = new StringBuilder (SIZE);
    for (int i = 0; aSB.length () < SIZE; ++i)
      aSB.append ("lorem ipsum ab dolor sit amet ").append (i).append (' ');
    m_sText = aSB.substring (0, SIZE);
    m_aBytes = m_sText.getBytes (StandardCharsets.ISO_8859_1);

    final StringBuilder aLines = new StringBuilder (SIZE);
    for (int i = 0; aLines.length () < SIZE; ++i)
      aLines.append ("line number ").append (i).append (" with some content\n");
    m_sLines = aLines.toString ();

    final StringBuilder aCsv = new StringBuilder ();
    final StringBuilder aCsv2 = new StringBuilder ();
    for (int i = 0; i < 200; ++i)
    {
      if (i > 0)
      {
        aCsv.append (',');
        aCsv2.append (", ");
      }
      aCsv.append ("value").append (i);
      aCsv2.append ("value").append (i);
    }
    m_sCsv = aCsv.toString ();
    m_sCsv2 = aCsv2.toString ();

    m_aKeys = new String [KEYS];
    m_aJdkProps = new Properties ();
    m_aPhProps = new NonBlockingProperties ();
    for (int i = 0; i < KEYS; ++i)
    {
      m_aKeys[i] = "some.property.key." + i;
      m_aJdkProps.setProperty (m_aKeys[i], "value" + i);
      m_aPhProps.setProperty (m_aKeys[i], "value" + i);
    }
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static void _writeBytes (final OutputStream aOS) throws IOException
  {
    for (int i = 0; i < SIZE; ++i)
      aOS.write (i);
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static void _writeChunks (final OutputStream aOS, final byte [] aData) throws IOException
  {
    for (int i = 0; i < SIZE; i += 64)
      aOS.write (aData, i, 64);
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static long _readBytes (final InputStream aIS) throws IOException
  {
    long nSum = 0;
    int n;
    while ((n = aIS.read ()) >= 0)
      nSum += n;
    return nSum;
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static long _readChunks (final InputStream aIS) throws IOException
  {
    final byte [] aBuf = new byte [4096];
    long nSum = 0;
    int n;
    while ((n = aIS.read (aBuf)) >= 0)
      nSum += n;
    return nSum;
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static long _readChars (final Reader aReader) throws IOException
  {
    long nSum = 0;
    int n;
    while ((n = aReader.read ()) >= 0)
      nSum += n;
    return nSum;
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static void _writeChars (final Writer aWriter, final String sText) throws IOException
  {
    for (int i = 0; i < sText.length (); ++i)
      aWriter.write (sText.charAt (i));
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static long _pushback (final PushbackInputStream aIS) throws IOException
  {
    long nSum = 0;
    int n;
    int nCount = 0;
    while ((n = aIS.read ()) >= 0)
    {
      nSum += n;
      if ((++nCount & 7) == 0)
      {
        aIS.unread (n);
        aIS.read ();
      }
    }
    return nSum;
  }

  @CompilerControl (CompilerControl.Mode.DONT_INLINE)
  private static long _pushback (final NonBlockingPushbackInputStream aIS) throws IOException
  {
    long nSum = 0;
    int n;
    int nCount = 0;
    while ((n = aIS.read ()) >= 0)
    {
      nSum += n;
      if ((++nCount & 7) == 0)
      {
        aIS.unread (n);
        aIS.read ();
      }
    }
    return nSum;
  }

  @Benchmark
  public byte [] baosWriteByte_jdk () throws IOException
  {
    final ByteArrayOutputStream aOS = new ByteArrayOutputStream ();
    _writeBytes (aOS);
    return aOS.toByteArray ();
  }

  @Benchmark
  public byte [] baosWriteByte_ph () throws IOException
  {
    final NonBlockingByteArrayOutputStream aOS = new NonBlockingByteArrayOutputStream ();
    _writeBytes (aOS);
    return aOS.toByteArray ();
  }

  @Benchmark
  public byte [] baosWriteByteLocal_jdk ()
  {
    final ByteArrayOutputStream aOS = new ByteArrayOutputStream ();
    for (int i = 0; i < SIZE; ++i)
      aOS.write (i);
    return aOS.toByteArray ();
  }

  @Benchmark
  public byte [] baosWriteByteLocal_ph ()
  {
    final NonBlockingByteArrayOutputStream aOS = new NonBlockingByteArrayOutputStream ();
    for (int i = 0; i < SIZE; ++i)
      aOS.write (i);
    return aOS.toByteArray ();
  }

  @Benchmark
  public byte [] baosWriteChunk_jdk () throws IOException
  {
    final ByteArrayOutputStream aOS = new ByteArrayOutputStream ();
    _writeChunks (aOS, m_aBytes);
    return aOS.toByteArray ();
  }

  @Benchmark
  public byte [] baosWriteChunk_ph () throws IOException
  {
    final NonBlockingByteArrayOutputStream aOS = new NonBlockingByteArrayOutputStream ();
    _writeChunks (aOS, m_aBytes);
    return aOS.toByteArray ();
  }

  @Benchmark
  public long baisReadByte_jdk () throws IOException
  {
    return _readBytes (new ByteArrayInputStream (m_aBytes));
  }

  @Benchmark
  public long baisReadByte_ph () throws IOException
  {
    return _readBytes (new NonBlockingByteArrayInputStream (m_aBytes));
  }

  @Benchmark
  public long bisReadByte_jdk () throws IOException
  {
    return _readBytes (new BufferedInputStream (new ByteArrayInputStream (m_aBytes)));
  }

  @Benchmark
  public long bisReadByte_ph () throws IOException
  {
    return _readBytes (new NonBlockingBufferedInputStream (new NonBlockingByteArrayInputStream (m_aBytes)));
  }

  @Benchmark
  public long bisReadChunk_jdk () throws IOException
  {
    return _readChunks (new BufferedInputStream (new ByteArrayInputStream (m_aBytes)));
  }

  @Benchmark
  public long bisReadChunk_ph () throws IOException
  {
    return _readChunks (new NonBlockingBufferedInputStream (new NonBlockingByteArrayInputStream (m_aBytes)));
  }

  @Benchmark
  public void bosWriteByte_jdk () throws IOException
  {
    final OutputStream aOS = new BufferedOutputStream (OutputStream.nullOutputStream ());
    _writeBytes (aOS);
    aOS.flush ();
  }

  @Benchmark
  public void bosWriteByte_ph () throws IOException
  {
    final OutputStream aOS = new NonBlockingBufferedOutputStream (OutputStream.nullOutputStream ());
    _writeBytes (aOS);
    aOS.flush ();
  }

  @Benchmark
  public int brReadLine_jdk () throws IOException
  {
    final BufferedReader aReader = new BufferedReader (new StringReader (m_sLines));
    int nLen = 0;
    String sLine;
    while ((sLine = aReader.readLine ()) != null)
      nLen += sLine.length ();
    return nLen;
  }

  @Benchmark
  public int brReadLine_ph () throws IOException
  {
    final NonBlockingBufferedReader aReader = new NonBlockingBufferedReader (new NonBlockingStringReader (m_sLines));
    int nLen = 0;
    String sLine;
    while ((sLine = aReader.readLine ()) != null)
      nLen += sLine.length ();
    return nLen;
  }

  @Benchmark
  public long brReadChar_jdk () throws IOException
  {
    return _readChars (new BufferedReader (new StringReader (m_sText)));
  }

  @Benchmark
  public long brReadChar_ph () throws IOException
  {
    return _readChars (new NonBlockingBufferedReader (new NonBlockingStringReader (m_sText)));
  }

  @Benchmark
  public void bwWriteChar_jdk () throws IOException
  {
    final Writer aWriter = new BufferedWriter (Writer.nullWriter ());
    _writeChars (aWriter, m_sText);
    aWriter.flush ();
  }

  @Benchmark
  public void bwWriteChar_ph () throws IOException
  {
    final Writer aWriter = new NonBlockingBufferedWriter (Writer.nullWriter ());
    _writeChars (aWriter, m_sText);
    aWriter.flush ();
  }

  @Benchmark
  public String swWriteChar_jdk () throws IOException
  {
    final StringWriter aWriter = new StringWriter ();
    _writeChars (aWriter, m_sText);
    return aWriter.toString ();
  }

  @Benchmark
  public String swWriteChar_ph () throws IOException
  {
    final NonBlockingStringWriter aWriter = new NonBlockingStringWriter ();
    _writeChars (aWriter, m_sText);
    return aWriter.getAsString ();
  }

  @Benchmark
  public long srReadChar_jdk () throws IOException
  {
    return _readChars (new StringReader (m_sText));
  }

  @Benchmark
  public long srReadChar_ph () throws IOException
  {
    return _readChars (new NonBlockingStringReader (m_sText));
  }

  @Benchmark
  public long pbisRead_jdk () throws IOException
  {
    return _pushback (new PushbackInputStream (new ByteArrayInputStream (m_aBytes)));
  }

  @Benchmark
  public long pbisRead_ph () throws IOException
  {
    return _pushback (new NonBlockingPushbackInputStream (new NonBlockingByteArrayInputStream (m_aBytes)));
  }

  @Benchmark
  public long pbrReadChar_jdk () throws IOException
  {
    return _readChars (new PushbackReader (new StringReader (m_sText)));
  }

  @Benchmark
  public long pbrReadChar_ph () throws IOException
  {
    return _readChars (new NonBlockingPushbackReader (new NonBlockingStringReader (m_sText)));
  }

  @Benchmark
  public int propsGet_jdk ()
  {
    int n = 0;
    for (final String sKey : m_aKeys)
      n += m_aJdkProps.getProperty (sKey).length ();
    return n;
  }

  @Benchmark
  public int propsGet_ph ()
  {
    int n = 0;
    for (final String sKey : m_aKeys)
      n += m_aPhProps.getProperty (sKey).length ();
    return n;
  }

  @Benchmark
  public Object propsBuild_jdk ()
  {
    final Properties aProps = new Properties ();
    for (final String sKey : m_aKeys)
      aProps.setProperty (sKey, sKey);
    return aProps;
  }

  @Benchmark
  public Object propsBuild_ph ()
  {
    final NonBlockingProperties aProps = new NonBlockingProperties ();
    for (final String sKey : m_aKeys)
      aProps.setProperty (sKey, sKey);
    return aProps;
  }

  @Benchmark
  public String replaceChar_jdk ()
  {
    return m_sText.replace ('a', 'b');
  }

  @Benchmark
  public String replaceChar_ph ()
  {
    return StringReplace.replaceAll (m_sText, 'a', 'b');
  }

  @Benchmark
  public String replaceCharMiss_jdk ()
  {
    return m_sText.replace ('#', 'b');
  }

  @Benchmark
  public String replaceCharMiss_ph ()
  {
    return StringReplace.replaceAll (m_sText, '#', 'b');
  }

  @Benchmark
  public String replaceStr_jdk ()
  {
    return m_sText.replace ("ab", "xyz");
  }

  @Benchmark
  public String replaceStr_ph ()
  {
    return StringReplace.replaceAll (m_sText, "ab", "xyz");
  }

  @Benchmark
  public String replaceRegexLiteral_jdk ()
  {
    return m_sText.replaceAll ("ab", "xyz");
  }

  @Benchmark
  public String replaceFirst_jdk ()
  {
    return m_sText.replaceFirst ("dolor", "xyz");
  }

  @Benchmark
  public String [] splitChar_jdk ()
  {
    return m_sCsv.split (",");
  }

  @Benchmark
  public String [] splitChar_ph ()
  {
    return StringHelper.getExplodedArray (',', m_sCsv);
  }

  @Benchmark
  public String [] splitStr_jdk ()
  {
    return m_sCsv2.split (", ");
  }

  @Benchmark
  public List <String> splitStr_ph ()
  {
    return StringHelper.getExploded (", ", m_sCsv2);
  }
}
