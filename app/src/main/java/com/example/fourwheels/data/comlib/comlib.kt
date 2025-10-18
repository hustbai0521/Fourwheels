package com.example.fourwheels.data.comlib



const val COM_FRAME_HEAD: UByte = 0x55u
const val COM_FRAME_END: UByte = 0xAAu
const val COM_FRAME_ESCAPE: UByte = 0xFFu

class ComFrame(
    var length: UByte,
    var data: ByteArray
)
fun float2ByteArray(float: Float): ByteArray {
    val bits = float.toBits()
    return byteArrayOf(
        (bits shr 24 and 0xFF).toByte(),
        (bits shr 16 and 0xFF).toByte(),
        (bits shr 8 and 0xFF).toByte(),
        (bits and 0xFF).toByte()
    )
}

fun dataprocess(angle:Float,percent:Float):ByteArray{

        var data = byteArrayOf()
        data += float2ByteArray(angle)
        data += float2ByteArray(percent)
    return data

}
fun frameEncode(frame:ComFrame):ByteArray{

    val sendBuf = ArrayList<Byte>()
    val length = frame.length

    sendBuf.add(COM_FRAME_HEAD.toByte())
   // sendBuf.add(length.toByte())

    var tempLength = length
    for (i in 0 until length.toInt()) {
        val temp = frame.data[i]
        if (temp.toUByte() == COM_FRAME_HEAD) {
            sendBuf.add(COM_FRAME_ESCAPE.toByte())
            tempLength++
        }
        sendBuf.add(temp)
    }
    sendBuf.add(COM_FRAME_END.toByte())
   // sendBuf[1] = (tempLength.toUInt() + 4u).toByte()
    return sendBuf.toByteArray()

}