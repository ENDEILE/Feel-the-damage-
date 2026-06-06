# Mock phone app for testing Feel The Damage mod HTTP contract.
# Usage: .\mock-phone-server.ps1 [-Port 8787]

param([int]$Port = 8787)

$listener = [System.Net.HttpListener]::new()
$listener.Prefixes.Add("http://127.0.0.1:$Port/")
$listener.Start()
Write-Host "Mock phone server listening on http://localhost:$Port/damage"
Write-Host "Press Ctrl+C to stop."

try {
    while ($listener.IsListening) {
        $context = $listener.GetContext()
        $request = $context.Request
        $reader = New-Object System.IO.StreamReader($request.InputStream)
        $body = $reader.ReadToEnd()
        $reader.Close()

        Write-Host "[$(Get-Date -Format 'HH:mm:ss')] $($request.HttpMethod) $($request.Url.AbsolutePath)"
        Write-Host $body

        $response = $context.Response
        $response.StatusCode = 200
        $buffer = [System.Text.Encoding]::UTF8.GetBytes('{"status":"ok"}')
        $response.ContentLength64 = $buffer.Length
        $response.OutputStream.Write($buffer, 0, $buffer.Length)
        $response.Close()
    }
} finally {
    $listener.Stop()
}
