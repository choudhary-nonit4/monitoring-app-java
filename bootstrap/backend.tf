
terraform {
  backend "s3" {
    bucket       = "orderflow-tfstate-638614235431-us-east-1"
    key          = "bootstrap/terraform.tfstate"
    region       = "us-east-1"
    encrypt      = true
    use_lockfile = true
  }
}
